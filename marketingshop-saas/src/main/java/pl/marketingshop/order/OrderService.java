package pl.marketingshop.order;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.marketingshop.budget.BudgetService;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cały cykl życia zamówienia. Kwoty i stany magazynowe liczone są wyłącznie po stronie serwera.
 *
 * <pre>
 * SUBMITTED ──akceptacja──▶ APPROVED ──wysyłka──▶ SHIPPED
 *     │
 *     ├──odrzucenie──▶ REJECTED   (zwrot budżetu i towaru)
 *     └──anulowanie──▶ CANCELLED  (zwrot budżetu i towaru)
 * </pre>
 */
@Service
@Transactional
public class OrderService {

    private final PurchaseOrderRepository orders;
    private final ProductRepository products;
    private final AppUserRepository users;
    private final BudgetService budgetService;
    private final ApplicationEventPublisher events;

    public OrderService(PurchaseOrderRepository orders, ProductRepository products,
                        AppUserRepository users, BudgetService budgetService, ApplicationEventPublisher events) {
        this.orders = orders;
        this.products = products;
        this.users = users;
        this.budgetService = budgetService;
        this.events = events;
    }

    /**
     * Składa zamówienie: rezerwuje towar i obciąża budżet. Wszystko albo nic.
     *
     * @param quantities identyfikator produktu → ilość
     */
    public PurchaseOrder placeOrder(CurrentUser current, Map<Long, Integer> quantities, String comment) {
        if (current.getRole() != Role.REP) {
            throw new OrderException("Zamówienia składają tylko przedstawiciele");
        }
        if (quantities == null || quantities.isEmpty()) {
            throw new OrderException("Koszyk jest pusty");
        }
        AppUser requester = users.lockByIdAndCompanyId(current.getId(), current.getCompanyId())
                .orElseThrow(() -> new OrderException("Nie znaleziono użytkownika"));

        PurchaseOrder order = new PurchaseOrder(requester.getCompany(), requester, blankToNull(comment));
        // Stała kolejność blokad (po id produktu) zapobiega zakleszczeniom przy równoległych zamówieniach.
        for (Map.Entry<Long, Integer> entry : new TreeMap<>(quantities).entrySet()) {
            int qty = entry.getValue() == null ? 0 : entry.getValue();
            if (qty <= 0) {
                throw new OrderException("Ilość musi być większa od zera");
            }
            Product product = products.lockByIdAndCompanyId(entry.getKey(), current.getCompanyId())
                    .filter(Product::isActive)
                    .orElseThrow(() -> new OrderException("Produkt jest niedostępny"));
            if (product.getStock() < qty) {
                throw new OrderException("Brak wystarczającej ilości: %s (dostępne: %d)"
                        .formatted(product.getName(), product.getStock()));
            }
            product.changeStock(-qty);
            order.addLine(product, qty);
        }

        if (requester.getBudget().compareTo(order.getTotal()) < 0) {
            throw new OrderException("Niewystarczający budżet: zamówienie %s zł, dostępne %s zł"
                    .formatted(order.getTotal(), requester.getBudget()));
        }

        orders.save(order);
        order.assignNumber();
        budgetService.charge(requester, order);
        events.publishEvent(new OrderSubmittedEvent(order.getId()));
        return order;
    }

    public void approve(CurrentUser current, Long orderId, String note) {
        PurchaseOrder order = loadForDecision(current, orderId);
        order.decide(OrderStatus.APPROVED, users.getReferenceById(current.getId()), blankToNull(note));
    }

    public void reject(CurrentUser current, Long orderId, String note) {
        PurchaseOrder order = loadForDecision(current, orderId);
        if (note == null || note.isBlank()) {
            throw new OrderException("Podaj powód odrzucenia");
        }
        AppUser by = users.getReferenceById(current.getId());
        order.decide(OrderStatus.REJECTED, by, note.trim());
        release(order, by);
    }

    /** Przedstawiciel może wycofać własne zamówienie, dopóki nie zostało rozpatrzone. */
    public void cancel(CurrentUser current, Long orderId) {
        PurchaseOrder order = find(current, orderId);
        if (!order.getRequester().getId().equals(current.getId())) {
            throw new OrderException("Możesz anulować tylko własne zamówienia");
        }
        requireStatus(order, OrderStatus.SUBMITTED);
        AppUser by = users.getReferenceById(current.getId());
        order.decide(OrderStatus.CANCELLED, by, "Anulowane przez zamawiającego");
        release(order, by);
    }

    public void ship(CurrentUser current, Long orderId) {
        if (current.getRole() != Role.WAREHOUSE && current.getRole() != Role.ADMIN) {
            throw new OrderException("Brak uprawnień do wysyłki");
        }
        PurchaseOrder order = find(current, orderId);
        requireStatus(order, OrderStatus.APPROVED);
        order.markShipped();
    }

    @Transactional(readOnly = true)
    public PurchaseOrder find(CurrentUser current, Long orderId) {
        PurchaseOrder order = orders.findByIdAndCompanyId(orderId, current.getCompanyId())
                .orElseThrow(() -> new OrderException("Nie znaleziono zamówienia"));
        if (!canView(current, order)) {
            throw new OrderException("Brak dostępu do zamówienia");
        }
        return order;
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> myOrders(CurrentUser current) {
        return orders.findByCompanyIdAndRequesterIdOrderByCreatedAtDesc(current.getCompanyId(), current.getId());
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> teamOrders(CurrentUser current) {
        if (current.getRole() == Role.ADMIN) {
            return orders.findByCompanyIdOrderByCreatedAtDesc(current.getCompanyId());
        }
        return orders.findForManager(current.getCompanyId(), current.getId());
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> warehouseQueue(CurrentUser current) {
        return orders.findByCompanyIdAndStatusInOrderByCreatedAtAsc(current.getCompanyId(),
                List.of(OrderStatus.APPROVED, OrderStatus.SHIPPED));
    }

    private boolean canView(CurrentUser current, PurchaseOrder order) {
        return switch (current.getRole()) {
            case ADMIN, WAREHOUSE -> true;
            case MANAGER -> isManagerOf(current, order);
            case REP -> order.getRequester().getId().equals(current.getId());
        };
    }

    private boolean isManagerOf(CurrentUser current, PurchaseOrder order) {
        AppUser manager = order.getRequester().getManager();
        return manager != null && manager.getId().equals(current.getId());
    }

    private PurchaseOrder loadForDecision(CurrentUser current, Long orderId) {
        PurchaseOrder order = orders.findByIdAndCompanyId(orderId, current.getCompanyId())
                .orElseThrow(() -> new OrderException("Nie znaleziono zamówienia"));
        boolean allowed = current.getRole() == Role.ADMIN
                || (current.getRole() == Role.MANAGER && isManagerOf(current, order));
        if (!allowed) {
            throw new OrderException("Nie możesz rozpatrywać tego zamówienia");
        }
        requireStatus(order, OrderStatus.SUBMITTED);
        return order;
    }

    /** Zwraca towar na magazyn i oddaje kwotę do budżetu zamawiającego. */
    private void release(PurchaseOrder order, AppUser by) {
        for (OrderLine line : order.getLines()) {
            products.lockByIdAndCompanyId(line.getProduct().getId(), order.getCompany().getId())
                    .orElseThrow()
                    .changeStock(line.getQuantity());
        }
        AppUser requester = users.lockByIdAndCompanyId(order.getRequester().getId(), order.getCompany().getId())
                .orElseThrow();
        budgetService.refund(requester, order, by);
    }

    private static void requireStatus(PurchaseOrder order, OrderStatus expected) {
        if (order.getStatus() != expected) {
            throw new OrderException("Zamówienie ma status „%s” – operacja niedostępna"
                    .formatted(order.getStatus().getLabel()));
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
