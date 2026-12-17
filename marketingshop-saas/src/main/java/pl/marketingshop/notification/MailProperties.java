package pl.marketingshop.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param baseUrl    publiczny adres aplikacji – używany w linkach w e-mailach
 * @param from       nadawca
 * @param redirectTo jeśli ustawione, wszystkie e-maile trafiają na ten adres (tryb demo/testowy)
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(String baseUrl, String from, String redirectTo) {

    public MailProperties {
        baseUrl = baseUrl == null || baseUrl.isBlank() ? "http://localhost:8080" : baseUrl.replaceAll("/+$", "");
        from = from == null || from.isBlank() ? "MarketingShop <no-reply@marketingshop.local>" : from;
        redirectTo = redirectTo == null || redirectTo.isBlank() ? null : redirectTo.trim();
    }
}
