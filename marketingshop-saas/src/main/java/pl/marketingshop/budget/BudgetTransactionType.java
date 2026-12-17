package pl.marketingshop.budget;

public enum BudgetTransactionType {
    ALLOCATION("Przydział budżetu"),
    ORDER("Zamówienie"),
    REFUND("Zwrot (odrzucenie/anulowanie)");

    private final String label;

    BudgetTransactionType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
