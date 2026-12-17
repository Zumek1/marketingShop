package pl.marketingshop.notification;

import jakarta.persistence.*;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.tenant.Company;

import java.time.LocalDateTime;

/** Dziennik wysłanych powiadomień – administrator widzi, kto i kiedy dostał jaką wiadomość. */
@Entity
public class EmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    private PurchaseOrder order;

    @Column(nullable = false)
    private String recipient;

    /** Faktyczny adres, gdy działa przekierowanie (app.mail.redirect-to). */
    private String deliveredTo;

    @Column(nullable = false)
    private String subject;

    @Lob
    @Column(nullable = false)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmailStatus status;

    @Column(length = 1000)
    private String error;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected EmailLog() {
    }

    public EmailLog(Company company, PurchaseOrder order, String recipient, String deliveredTo, String subject,
                    String body, EmailStatus status, String error) {
        this.company = company;
        this.order = order;
        this.recipient = recipient;
        this.deliveredTo = deliveredTo;
        this.subject = subject;
        this.body = body;
        this.status = status;
        this.error = error;
    }

    public Long getId() { return id; }
    public PurchaseOrder getOrder() { return order; }
    public String getRecipient() { return recipient; }
    public String getDeliveredTo() { return deliveredTo; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public EmailStatus getStatus() { return status; }
    public String getError() { return error; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
