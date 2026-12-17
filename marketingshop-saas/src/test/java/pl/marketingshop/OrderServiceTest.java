package pl.marketingshop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.marketingshop.budget.BudgetService;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.order.OrderException;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.order.OrderStatus;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.tenant.Company;
import pl.marketingshop.tenant.CompanyRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"app.demo-data=false", "spring.datasource.url=jdbc:h2:mem:orders;DB_CLOSE_DELAY=-1"})
@Transactional
class OrderServiceTest {

    @Autowired CompanyRepository companies;
    @Autowired AppUserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderService orderService;
    @Autowired BudgetService budgetService;

    Company company;
    AppUser admin, manager, otherManager, rep, warehouse;
    Product leaflet, rollUp;

    @BeforeEach
    void setUp() {
        company = companies.save(new Company("Test", "test"));
        admin = users.save(new AppUser(company, "a@t.pl", "x", "Admin", Role.ADMIN, null));
        manager = users.save(new AppUser(company, "m@t.pl", "x", "Manager", Role.MANAGER, "N"));
        otherManager = users.save(new AppUser(company, "m2@t.pl", "x", "Manager 2", Role.MANAGER, "S"));
        warehouse = users.save(new AppUser(company, "w@t.pl", "x", "Mag", Role.WAREHOUSE, null));
        rep = new AppUser(company, "r@t.pl", "x", "Rep", Role.REP, "N");
        rep.setManager(manager);
        rep = users.save(rep);
        leaflet = products.save(new Product(company, "L1", "Ulotka", "Druki", null, new BigDecimal("10.00"), 100));
        rollUp = products.save(new Product(company, "R1", "Roll-up", "Stoiska", null, new BigDecimal("300.00"), 2));
        budgetService.allocate(cu(admin), rep.getId(), new BigDecimal("1000.00"), "start");
    }

    @Test
    void placingOrderChargesBudgetAndReservesStock() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 5, rollUp.getId(), 1), "test");

        assertThat(order.getTotal()).isEqualByComparingTo("350.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUBMITTED);
        assertThat(order.getNumber()).startsWith("ZAM-");
        assertThat(rep.getBudget()).isEqualByComparingTo("650.00");
        assertThat(leaflet.getStock()).isEqualTo(95);
        assertThat(rollUp.getStock()).isEqualTo(1);
    }

    @Test
    void orderOverStockOrBudgetIsRejected() {
        assertThatThrownBy(() -> orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 101), null))
                .isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 50, rollUp.getId(), 2), null))
                .isInstanceOf(OrderException.class)
                .hasMessageContaining("budżet");
    }

    @Test
    void nonPositiveQuantityIsRejected() {
        assertThatThrownBy(() -> orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), -3), null))
                .isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 0), null))
                .isInstanceOf(OrderException.class);
    }

    @Test
    void rejectionRefundsBudgetAndReturnsStock() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(rollUp.getId(), 2), null);
        assertThat(rep.getBudget()).isEqualByComparingTo("400.00");

        orderService.reject(cu(manager), order.getId(), "za drogo");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(rep.getBudget()).isEqualByComparingTo("1000.00");
        assertThat(rollUp.getStock()).isEqualTo(2);
    }

    @Test
    void onlyOwnManagerOrAdminCanDecide() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 1), null);

        assertThatThrownBy(() -> orderService.approve(cu(otherManager), order.getId(), null))
                .isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.approve(cu(rep), order.getId(), null))
                .isInstanceOf(OrderException.class);

        orderService.approve(cu(manager), order.getId(), null);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.APPROVED);
    }

    @Test
    void fullLifecycleAndInvalidTransitions() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 1), null);

        assertThatThrownBy(() -> orderService.ship(cu(warehouse), order.getId()))
                .as("nie można wysłać niezaakceptowanego").isInstanceOf(OrderException.class);

        orderService.approve(cu(manager), order.getId(), null);
        assertThatThrownBy(() -> orderService.cancel(cu(rep), order.getId()))
                .as("nie można anulować zaakceptowanego").isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.reject(cu(manager), order.getId(), "x"))
                .as("nie można odrzucić dwa razy rozpatrzonego").isInstanceOf(OrderException.class);

        orderService.ship(cu(warehouse), order.getId());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(order.getShippedAt()).isNotNull();
    }

    @Test
    void cancellationByRequesterRefunds() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 10), null);
        orderService.cancel(cu(rep), order.getId());

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(rep.getBudget()).isEqualByComparingTo("1000.00");
        assertThat(leaflet.getStock()).isEqualTo(100);
    }

    @Test
    void tenantsAreIsolated() {
        PurchaseOrder order = orderService.placeOrder(cu(rep), Map.of(leaflet.getId(), 1), null);

        Company other = companies.save(new Company("Inna", "inna"));
        AppUser foreignAdmin = users.save(new AppUser(other, "x@inna.pl", "x", "Obcy", Role.ADMIN, null));
        AppUser foreignRep = users.save(new AppUser(other, "y@inna.pl", "x", "Obcy PM", Role.REP, null));
        budgetService.allocate(cu(foreignAdmin), foreignRep.getId(), new BigDecimal("1000"), null);

        assertThatThrownBy(() -> orderService.find(cu(foreignAdmin), order.getId()))
                .isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.approve(cu(foreignAdmin), order.getId(), null))
                .isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> orderService.placeOrder(cu(foreignRep), Map.of(leaflet.getId(), 1), null))
                .as("nie można zamówić produktu innej firmy").isInstanceOf(OrderException.class);
        assertThatThrownBy(() -> budgetService.allocate(cu(foreignAdmin), rep.getId(), BigDecimal.TEN, null))
                .as("nie można zmienić budżetu pracownika innej firmy").isInstanceOf(OrderException.class);
    }

    private static CurrentUser cu(AppUser user) {
        return new CurrentUser(user);
    }
}
