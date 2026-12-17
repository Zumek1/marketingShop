package pl.marketingshop.catalog;

import jakarta.persistence.*;
import pl.marketingshop.tenant.Company;

import java.math.BigDecimal;

@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @Column(nullable = false)
    private String sku;

    @Column(nullable = false)
    private String name;

    private String category;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    private int stock;

    private boolean active = true;

    protected Product() {
    }

    public Product(Company company, String sku, String name, String category, String description,
                   BigDecimal price, int stock) {
        this.company = company;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.stock = stock;
    }

    public void update(String sku, String name, String category, String description,
                       BigDecimal price, int stock, boolean active) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.active = active;
    }

    public void changeStock(int delta) {
        if (stock + delta < 0) {
            throw new IllegalStateException("Stan magazynowy nie może być ujemny");
        }
        this.stock += delta;
    }

    public Long getId() { return id; }
    public Company getCompany() { return company; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public boolean isActive() { return active; }
}
