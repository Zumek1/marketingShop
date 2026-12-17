package pl.marketingshop.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.marketingshop.order.OrderSubmittedEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Wysyła powiadomienia dopiero po zapisaniu zamówienia w bazie i w tle (użytkownik nie czeka na SMTP).
 * Zamówienia z danych demo tworzone przy starcie aplikacji są pomijane.
 */
@Component
public class OrderNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationListener.class);

    private final NotificationService notifications;
    private final TaskExecutor executor;
    private final AtomicBoolean ready = new AtomicBoolean(false);

    public OrderNotificationListener(NotificationService notifications, TaskExecutor executor) {
        this.notifications = notifications;
        this.executor = executor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        ready.set(true);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderSubmitted(OrderSubmittedEvent event) {
        if (!ready.get()) {
            return;
        }
        executor.execute(() -> {
            try {
                notifications.notifyOrderSubmitted(event.orderId());
            } catch (Exception e) {
                log.error("Błąd powiadomienia o zamówieniu {}", event.orderId(), e);
            }
        });
    }
}
