package pl.marketingshop.order;

public enum OrderStatus {
    SUBMITTED("Oczekuje na akceptację", "warn"),
    APPROVED("Zaakceptowane", "info"),
    REJECTED("Odrzucone", "danger"),
    CANCELLED("Anulowane", "muted"),
    SHIPPED("Wysłane", "ok");

    private final String label;
    private final String css;

    OrderStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() { return label; }
    public String getCss() { return css; }

    /** Czy zamówienie obciąża budżet (nie zostało odrzucone ani anulowane). */
    public boolean isCharged() {
        return this != REJECTED && this != CANCELLED;
    }
}
