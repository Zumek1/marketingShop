package pl.marketingshop.order;

/** Publikowane po złożeniu zamówienia; obsługiwane dopiero po zatwierdzeniu transakcji. */
public record OrderSubmittedEvent(Long orderId) {
}
