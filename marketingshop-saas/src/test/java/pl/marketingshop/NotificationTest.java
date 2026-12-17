package pl.marketingshop;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import pl.marketingshop.budget.BudgetService;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.notification.EmailLog;
import pl.marketingshop.notification.EmailLogRepository;
import pl.marketingshop.notification.EmailStatus;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.tenant.Company;
import pl.marketingshop.tenant.CompanyRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Powiadomienia przez prawdziwy (testowy) serwer SMTP. Bez @Transactional – e-mail idzie dopiero po commicie. */
@SpringBootTest(properties = {
        "app.demo-data=false",
        "spring.datasource.url=jdbc:h2:mem:notif;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=3025",
        "spring.mail.properties.mail.smtp.auth=false",
        "app.mail.base-url=https://demo.example.com"})
class NotificationTest {

    @RegisterExtension
    static GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired TransactionTemplate tx;
    @Autowired CompanyRepository companies;
    @Autowired AppUserRepository users;
    @Autowired ProductRepository products;
    @Autowired BudgetService budgetService;
    @Autowired OrderService orderService;
    @Autowired EmailLogRepository emailLogs;

    @Test
    void managerGetsEmailWhenOrderIsSubmitted() throws Exception {
        long[] ids = setUp("a", true);

        Long orderId = tx.execute(s -> orderService.placeOrder(
                new CurrentUser(users.findById(ids[0]).orElseThrow()), Map.of(ids[1], 3), "Kongres w Sopocie").getId());

        assertThat(smtp.waitForIncomingEmail(5000, 1)).isTrue();
        MimeMessage mail = smtp.getReceivedMessages()[0];
        String body = GreenMailUtil.getBody(mail);
        assertThat(mail.getAllRecipients()[0].toString()).isEqualTo("kierownik-a@t.pl");
        assertThat(mail.getSubject()).startsWith("Do akceptacji: ZAM-").contains("Rep a").contains("60,00 zł");
        assertThat(body).contains("Kongres w Sopocie").contains("https://demo.example.com/orders/" + orderId);

        List<EmailLog> logs = waitForLogs(orderId);
        assertThat(logs).singleElement().extracting(EmailLog::getStatus).isEqualTo(EmailStatus.SENT);
    }

    @Test
    void adminsAreNotifiedWhenRepHasNoManager() throws Exception {
        long[] ids = setUp("b", false);

        Long orderId = tx.execute(s -> orderService.placeOrder(
                new CurrentUser(users.findById(ids[0]).orElseThrow()), Map.of(ids[1], 1), null).getId());

        assertThat(smtp.waitForIncomingEmail(5000, 1)).isTrue();
        assertThat(smtp.getReceivedMessages()[0].getAllRecipients()[0].toString()).isEqualTo("admin-b@t.pl");
        assertThat(waitForLogs(orderId)).hasSize(1);
    }

    /** @return [id przedstawiciela, id produktu] */
    private long[] setUp(String key, boolean withManager) {
        return tx.execute(s -> {
            Company c = companies.save(new Company("Firma " + key, "firma-" + key));
            AppUser admin = users.save(new AppUser(c, "admin-" + key + "@t.pl", "x", "Admin " + key, Role.ADMIN, null));
            AppUser rep = new AppUser(c, "rep-" + key + "@t.pl", "x", "Rep " + key, Role.REP, "Północ");
            if (withManager) {
                rep.setManager(users.save(new AppUser(c, "kierownik-" + key + "@t.pl", "x", "Kierownik " + key, Role.MANAGER, "Północ")));
            }
            rep = users.save(rep);
            Product p = products.save(new Product(c, "P1", "Ulotka", "Druki", null, new BigDecimal("20.00"), 50));
            budgetService.allocate(new CurrentUser(admin), rep.getId(), new BigDecimal("500"), null);
            return new long[]{rep.getId(), p.getId()};
        });
    }

    private List<EmailLog> waitForLogs(Long orderId) throws InterruptedException {
        for (int i = 0; i < 50; i++) {
            List<EmailLog> logs = emailLogs.findByOrderId(orderId);
            if (!logs.isEmpty()) {
                return logs;
            }
            Thread.sleep(100);
        }
        return List.of();
    }

}
