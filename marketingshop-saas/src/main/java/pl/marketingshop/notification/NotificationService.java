package pl.marketingshop.notification;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;
import pl.marketingshop.order.OrderStatus;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.order.PurchaseOrderRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.Role;

import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final Locale PL = Locale.forLanguageTag("pl-PL");

    private final PurchaseOrderRepository orders;
    private final AppUserRepository users;
    private final EmailLogRepository emailLogs;
    private final ITemplateEngine templates;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties props;

    public NotificationService(PurchaseOrderRepository orders, AppUserRepository users, EmailLogRepository emailLogs,
                               ITemplateEngine templates, ObjectProvider<JavaMailSender> mailSender,
                               MailProperties props) {
        this.orders = orders;
        this.users = users;
        this.emailLogs = emailLogs;
        this.templates = templates;
        this.mailSender = mailSender;
        this.props = props;
    }

    /** E-mail do przełożonego (a gdy go brak – do administratorów firmy) o zamówieniu czekającym na decyzję. */
    @Transactional
    public void notifyOrderSubmitted(Long orderId) {
        PurchaseOrder order = orders.findById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.SUBMITTED) {
            return; // zamówienie mogło zostać już rozpatrzone lub anulowane
        }
        AppUser requester = order.getRequester();
        List<AppUser> recipients = requester.getManager() != null && requester.getManager().isActive()
                ? List.of(requester.getManager())
                : users.findByCompanyIdAndRoleOrderByFullName(order.getCompany().getId(), Role.ADMIN).stream()
                    .filter(AppUser::isActive).toList();

        String subject = "Do akceptacji: %s · %s · %s".formatted(
                order.getNumber(), requester.getFullName(), money(order.getTotal()));

        for (AppUser recipient : recipients) {
            Context ctx = new Context(PL);
            ctx.setVariable("order", order);
            ctx.setVariable("recipient", recipient);
            ctx.setVariable("link", props.baseUrl() + "/orders/" + order.getId());
            ctx.setVariable("approvalsLink", props.baseUrl() + "/approvals");
            String html = templates.process("mail/order-submitted", ctx);
            send(order, recipient.getEmail(), subject, html);
        }
    }

    private void send(PurchaseOrder order, String recipient, String subject, String html) {
        String deliverTo = props.redirectTo() != null ? props.redirectTo() : recipient;
        JavaMailSender sender = mailSender.getIfAvailable();
        EmailStatus status;
        String error = null;
        if (sender == null) {
            status = EmailStatus.LOGGED;
            log.info("SMTP nie jest skonfigurowany – e-mail tylko w dzienniku: {} → {}", subject, recipient);
        } else {
            try {
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
                helper.setFrom(props.from());
                helper.setTo(deliverTo);
                helper.setSubject(deliverTo.equals(recipient) ? subject : subject + " [dla: " + recipient + "]");
                helper.setText(html, true);
                sender.send(message);
                status = EmailStatus.SENT;
            } catch (Exception e) {
                status = EmailStatus.FAILED;
                error = e.getClass().getSimpleName() + ": " + e.getMessage();
                log.warn("Nie udało się wysłać e-maila do {}: {}", deliverTo, error);
            }
        }
        emailLogs.save(new EmailLog(order.getCompany(), order, recipient,
                deliverTo.equals(recipient) ? null : deliverTo, subject, html, status,
                error == null ? null : error.substring(0, Math.min(error.length(), 1000))));
    }

    static String money(java.math.BigDecimal amount) {
        NumberFormat f = NumberFormat.getNumberInstance(PL);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(amount) + " zł";
    }
}
