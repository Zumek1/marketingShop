package pl.marketingshop.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.marketingshop.order.OrderLine;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.order.OrderStatus;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportService {

    public record Kpis(BigDecimal spent, BigDecimal remainingBudget, long pendingCount,
                       BigDecimal pendingValue, long ordersCount) {
    }

    public record UserRow(String name, String region, BigDecimal budget, BigDecimal spent,
                          long orders, long pending, int utilizationPct) {
    }

    public record ProductRow(String name, long quantity, BigDecimal value) {
    }

    public record RegionRow(String region, BigDecimal spent, int sharePct) {
    }

    public record Report(Kpis kpis, List<UserRow> users, List<ProductRow> products, List<RegionRow> regions) {
    }

    private final OrderService orderService;
    private final AppUserRepository users;

    public ReportService(OrderService orderService, AppUserRepository users) {
        this.orderService = orderService;
        this.users = users;
    }

    /** Raport dla administratora (cała firma) lub kierownika (jego zespół). */
    public Report build(CurrentUser current) {
        List<PurchaseOrder> orders = orderService.teamOrders(current);
        List<AppUser> reps = users.findByCompanyIdAndRoleOrderByFullName(current.getCompanyId(), Role.REP).stream()
                .filter(u -> current.getRole() == Role.ADMIN
                        || (u.getManager() != null && u.getManager().getId().equals(current.getId())))
                .toList();

        List<PurchaseOrder> charged = orders.stream().filter(o -> o.getStatus().isCharged()).toList();
        List<PurchaseOrder> pending = orders.stream().filter(o -> o.getStatus() == OrderStatus.SUBMITTED).toList();

        Kpis kpis = new Kpis(
                sum(charged),
                reps.stream().map(AppUser::getBudget).reduce(BigDecimal.ZERO, BigDecimal::add),
                pending.size(),
                sum(pending),
                orders.size());

        Map<Long, List<PurchaseOrder>> byUser = orders.stream()
                .collect(Collectors.groupingBy(o -> o.getRequester().getId()));
        List<UserRow> userRows = reps.stream().map(u -> {
            List<PurchaseOrder> own = byUser.getOrDefault(u.getId(), List.of());
            BigDecimal spent = sum(own.stream().filter(o -> o.getStatus().isCharged()).toList());
            BigDecimal total = spent.add(u.getBudget());
            int pct = total.signum() == 0 ? 0 : spent.multiply(BigDecimal.valueOf(100))
                    .divide(total, 0, java.math.RoundingMode.HALF_UP).intValue();
            long pend = own.stream().filter(o -> o.getStatus() == OrderStatus.SUBMITTED).count();
            return new UserRow(u.getFullName(), u.getRegion(), u.getBudget(), spent, own.size(), pend, pct);
        }).sorted(Comparator.comparing(UserRow::spent).reversed()).toList();

        Map<String, long[]> qty = new HashMap<>();
        Map<String, BigDecimal> value = new HashMap<>();
        Map<String, BigDecimal> regionSpent = new TreeMap<>();
        for (PurchaseOrder o : charged) {
            for (OrderLine l : o.getLines()) {
                qty.computeIfAbsent(l.getProductName(), k -> new long[1])[0] += l.getQuantity();
                value.merge(l.getProductName(), l.getLineTotal(), BigDecimal::add);
            }
            String region = Optional.ofNullable(o.getRequester().getRegion()).orElse("—");
            regionSpent.merge(region, o.getTotal(), BigDecimal::add);
        }
        List<ProductRow> productRows = value.entrySet().stream()
                .map(e -> new ProductRow(e.getKey(), qty.get(e.getKey())[0], e.getValue()))
                .sorted(Comparator.comparing(ProductRow::value).reversed())
                .limit(10)
                .toList();

        BigDecimal totalSpent = kpis.spent();
        List<RegionRow> regionRows = regionSpent.entrySet().stream()
                .map(e -> new RegionRow(e.getKey(), e.getValue(), totalSpent.signum() == 0 ? 0
                        : e.getValue().multiply(BigDecimal.valueOf(100))
                        .divide(totalSpent, 0, java.math.RoundingMode.HALF_UP).intValue()))
                .sorted(Comparator.comparing(RegionRow::spent).reversed())
                .toList();

        return new Report(kpis, userRows, productRows, regionRows);
    }

    /** Eksport pozycji zamówień do CSV (separator ; – otwiera się poprawnie w polskim Excelu). */
    public String ordersCsv(CurrentUser current) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Numer;Data;Zamawiający;Region;Status;Produkt;Ilość;Cena jedn.;Wartość\n");
        for (PurchaseOrder o : orderService.teamOrders(current)) {
            for (OrderLine l : o.getLines()) {
                sb.append(String.join(";",
                        o.getNumber(),
                        o.getCreatedAt().toLocalDate().toString(),
                        csv(o.getRequester().getFullName()),
                        csv(Objects.toString(o.getRequester().getRegion(), "")),
                        o.getStatus().getLabel(),
                        csv(l.getProductName()),
                        String.valueOf(l.getQuantity()),
                        l.getUnitPrice().toPlainString().replace('.', ','),
                        l.getLineTotal().toPlainString().replace('.', ',')
                )).append('\n');
            }
        }
        return sb.toString();
    }

    private static BigDecimal sum(List<PurchaseOrder> orders) {
        return orders.stream().map(PurchaseOrder::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String csv(String value) {
        String v = value.replace("\"", "\"\"");
        // Ochrona przed wstrzykiwaniem formuł w arkuszu kalkulacyjnym.
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v + "\"";
    }
}
