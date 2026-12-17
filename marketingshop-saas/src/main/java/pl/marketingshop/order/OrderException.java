package pl.marketingshop.order;

/** Błąd reguły biznesowej, pokazywany użytkownikowi jako komunikat. */
public class OrderException extends RuntimeException {
    public OrderException(String message) {
        super(message);
    }
}
