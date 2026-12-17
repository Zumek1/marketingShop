package pl.marketingshop.user;

public enum Role {
    REP("Przedstawiciel"),
    MANAGER("Kierownik regionalny"),
    WAREHOUSE("Magazyn"),
    ADMIN("Administrator");

    private final String label;

    Role(String label) { this.label = label; }

    public String getLabel() { return label; }
}
