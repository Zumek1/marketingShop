package pl.marketingshop.notification;

public enum EmailStatus {
    SENT("Wysłany", "ok"),
    LOGGED("Tylko w dzienniku (brak SMTP)", "muted"),
    FAILED("Błąd wysyłki", "danger");

    private final String label;
    private final String css;

    EmailStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() { return label; }
    public String getCss() { return css; }
}
