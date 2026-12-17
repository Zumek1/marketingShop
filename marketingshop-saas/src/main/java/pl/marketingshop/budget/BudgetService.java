package pl.marketingshop.budget;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.marketingshop.order.OrderException;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;

import java.math.BigDecimal;

@Service
@Transactional
public class BudgetService {

    private final BudgetTransactionRepository transactions;
    private final AppUserRepository users;

    public BudgetService(BudgetTransactionRepository transactions, AppUserRepository users) {
        this.transactions = transactions;
        this.users = users;
    }

    /** Ręczna korekta budżetu przez administratora (dodatnia lub ujemna). */
    public void allocate(CurrentUser admin, Long userId, BigDecimal amount, String note) {
        if (amount == null || amount.signum() == 0) {
            throw new OrderException("Kwota musi być różna od zera");
        }
        AppUser user = users.lockByIdAndCompanyId(userId, admin.getCompanyId())
                .orElseThrow(() -> new OrderException("Nie znaleziono użytkownika"));
        if (user.getBudget().add(amount).signum() < 0) {
            throw new OrderException("Budżet po korekcie byłby ujemny");
        }
        AppUser adminUser = users.getReferenceById(admin.getId());
        record(user, BudgetTransactionType.ALLOCATION, amount, null, adminUser, note);
    }

    void record(AppUser user, BudgetTransactionType type, BigDecimal amount, PurchaseOrder order,
                AppUser createdBy, String note) {
        user.changeBudget(amount);
        transactions.save(new BudgetTransaction(user, type, amount, order, createdBy, note));
    }

    public void charge(AppUser user, PurchaseOrder order) {
        record(user, BudgetTransactionType.ORDER, order.getTotal().negate(), order, user, null);
    }

    public void refund(AppUser user, PurchaseOrder order, AppUser by) {
        record(user, BudgetTransactionType.REFUND, order.getTotal(), order, by, null);
    }
}
