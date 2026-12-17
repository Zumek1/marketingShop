package pl.marketingshop.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.marketingshop.budget.BudgetTransactionRepository;
import pl.marketingshop.order.OrderException;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.order.OrderStatus;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.user.CurrentUser;

import java.util.List;

/** Historia zamówień, szczegóły i wszystkie zmiany statusu. */
@Controller
public class OrderController {

    private final OrderService orderService;
    private final BudgetTransactionRepository budgetTransactions;

    public OrderController(OrderService orderService, BudgetTransactionRepository budgetTransactions) {
        this.orderService = orderService;
        this.budgetTransactions = budgetTransactions;
    }

    @GetMapping("/orders")
    public String myOrders(@AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("orders", orderService.myOrders(me));
        model.addAttribute("budgetHistory",
                budgetTransactions.findByCompanyIdAndUserIdOrderByCreatedAtDescIdDesc(me.getCompanyId(), me.getId()));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String details(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, Model model,
                          RedirectAttributes ra) {
        try {
            model.addAttribute("order", orderService.find(me, id));
            return "order";
        } catch (OrderException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:" + HomeController.homePath(me);
        }
    }

    @GetMapping("/approvals")
    public String approvals(@AuthenticationPrincipal CurrentUser me, Model model) {
        List<PurchaseOrder> all = orderService.teamOrders(me);
        model.addAttribute("pending", all.stream().filter(o -> o.getStatus() == OrderStatus.SUBMITTED).toList());
        model.addAttribute("decided", all.stream().filter(o -> o.getStatus() != OrderStatus.SUBMITTED).limit(30).toList());
        return "approvals";
    }

    @GetMapping("/warehouse")
    public String warehouse(@AuthenticationPrincipal CurrentUser me, Model model) {
        List<PurchaseOrder> all = orderService.warehouseQueue(me);
        model.addAttribute("toShip", all.stream().filter(o -> o.getStatus() == OrderStatus.APPROVED).toList());
        model.addAttribute("shipped", all.stream().filter(o -> o.getStatus() == OrderStatus.SHIPPED)
                .sorted((a, b) -> b.getShippedAt().compareTo(a.getShippedAt())).limit(20).toList());
        return "warehouse";
    }

    @PostMapping("/orders/{id}/approve")
    public String approve(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
                          @RequestParam(required = false) String note, RedirectAttributes ra) {
        return run(ra, "/approvals", "Zamówienie zaakceptowane", () -> orderService.approve(me, id, note));
    }

    @PostMapping("/orders/{id}/reject")
    public String reject(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
                         @RequestParam(required = false) String note, RedirectAttributes ra) {
        return run(ra, "/approvals", "Zamówienie odrzucone – budżet i towar zostały zwrócone",
                () -> orderService.reject(me, id, note));
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, RedirectAttributes ra) {
        return run(ra, "/orders/" + id, "Zamówienie anulowane – budżet został zwrócony",
                () -> orderService.cancel(me, id));
    }

    @PostMapping("/orders/{id}/ship")
    public String ship(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, RedirectAttributes ra) {
        return run(ra, "/warehouse", "Oznaczono jako wysłane", () -> orderService.ship(me, id));
    }

    private static String run(RedirectAttributes ra, String target, String successMessage, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("success", successMessage);
        } catch (OrderException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + target;
    }
}
