package pl.marketingshop.user;

import jakarta.persistence.*;
import pl.marketingshop.tenant.Company;

import java.math.BigDecimal;

@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private String region;

    /** Przełożony akceptujący zamówienia (dla przedstawicieli). */
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser manager;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budget = BigDecimal.ZERO;

    private boolean active = true;

    protected AppUser() {
    }

    public AppUser(Company company, String email, String passwordHash, String fullName, Role role, String region) {
        this.company = company;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.region = region;
    }

    public void changeBudget(BigDecimal delta) {
        this.budget = this.budget.add(delta);
    }

    public Long getId() { return id; }
    public Company getCompany() { return company; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public String getRegion() { return region; }
    public AppUser getManager() { return manager; }
    public void setManager(AppUser manager) { this.manager = manager; }
    public BigDecimal getBudget() { return budget; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
