package pl.marketingshop.order;

import jakarta.persistence.*;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.tenant.Company;
import pl.marketingshop.user.AppUser;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    private String number;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser requester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.SUBMITTED;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(length = 500)
    private String comment;

    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser decidedBy;

    private LocalDateTime decidedAt;

    @Column(length = 500)
    private String decisionNote;

    private LocalDateTime shippedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected PurchaseOrder() {
    }

    PurchaseOrder(Company company, AppUser requester, String comment) {
        this.company = company;
        this.requester = requester;
        this.comment = comment;
    }

    void addLine(Product product, int quantity) {
        OrderLine line = new OrderLine(this, product, quantity);
        lines.add(line);
        total = total.add(line.getLineTotal());
    }

    void assignNumber() {
        this.number = "ZAM-%d-%05d".formatted(createdAt.getYear(), id);
    }

    void decide(OrderStatus newStatus, AppUser by, String note) {
        this.status = newStatus;
        this.decidedBy = by;
        this.decidedAt = LocalDateTime.now();
        this.decisionNote = note;
    }

    void markShipped() {
        this.status = OrderStatus.SHIPPED;
        this.shippedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Company getCompany() { return company; }
    public String getNumber() { return number; }
    public AppUser getRequester() { return requester; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public AppUser getDecidedBy() { return decidedBy; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public LocalDateTime getShippedAt() { return shippedAt; }
    public List<OrderLine> getLines() { return lines; }
}
