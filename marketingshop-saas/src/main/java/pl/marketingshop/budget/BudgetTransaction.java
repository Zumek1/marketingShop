package pl.marketingshop.budget;

import jakarta.persistence.*;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.tenant.Company;
import pl.marketingshop.user.AppUser;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Wpis w historii budżetu: każda zmiana salda jest zapisywana (ślad audytowy). */
@Entity
public class BudgetTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BudgetTransactionType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal balanceAfter;

    @ManyToOne(fetch = FetchType.LAZY)
    private PurchaseOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser createdBy;

    private String note;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected BudgetTransaction() {
    }

    public BudgetTransaction(AppUser user, BudgetTransactionType type, BigDecimal amount,
                             PurchaseOrder order, AppUser createdBy, String note) {
        this.company = user.getCompany();
        this.user = user;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = user.getBudget();
        this.order = order;
        this.createdBy = createdBy;
        this.note = note;
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public BudgetTransactionType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public PurchaseOrder getOrder() { return order; }
    public AppUser getCreatedBy() { return createdBy; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
