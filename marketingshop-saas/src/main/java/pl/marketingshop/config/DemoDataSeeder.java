package pl.marketingshop.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.marketingshop.budget.BudgetService;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.tenant.Company;
import pl.marketingshop.tenant.CompanyRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Dane demonstracyjne: dwie firmy (żeby pokazać izolację danych), użytkownicy, katalog i przykładowe zamówienia. */
@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    public static final String DEMO_PASSWORD = "demo1234";

    private final CompanyRepository companies;
    private final AppUserRepository users;
    private final ProductRepository products;
    private final BudgetService budgetService;
    private final OrderService orderService;
    private final PasswordEncoder encoder;

    public DemoDataSeeder(CompanyRepository companies, AppUserRepository users, ProductRepository products,
                          BudgetService budgetService, OrderService orderService, PasswordEncoder encoder) {
        this.companies = companies;
        this.users = users;
        this.products = products;
        this.budgetService = budgetService;
        this.orderService = orderService;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (companies.count() > 0) {
            return;
        }
        String hash = encoder.encode(DEMO_PASSWORD);

        // ---------- Firma 1: farmacja ----------
        Company pharma = companies.save(new Company("Pharma Demo sp. z o.o.", "pharma-demo"));
        AppUser admin = users.save(new AppUser(pharma, "admin@pharma.demo", hash, "Anna Administratorka", Role.ADMIN, null));
        AppUser mgrN = users.save(new AppUser(pharma, "kierownik.polnoc@pharma.demo", hash, "Marek Nowicki", Role.MANAGER, "Północ"));
        AppUser mgrS = users.save(new AppUser(pharma, "kierownik.poludnie@pharma.demo", hash, "Ewa Sowa", Role.MANAGER, "Południe"));
        users.save(new AppUser(pharma, "magazyn@pharma.demo", hash, "Tomasz Magazynier", Role.WAREHOUSE, null));

        AppUser rep1 = rep(pharma, "pm1@pharma.demo", hash, "Piotr Kowalski", "Północ", mgrN);
        AppUser rep2 = rep(pharma, "pm2@pharma.demo", hash, "Kasia Wiśniewska", "Północ", mgrN);
        AppUser rep3 = rep(pharma, "pm3@pharma.demo", hash, "Jan Zieliński", "Południe", mgrS);
        AppUser rep4 = rep(pharma, "pm4@pharma.demo", hash, "Magda Lewandowska", "Południe", mgrS);

        List<Product> p = products.saveAll(List.of(
                new Product(pharma, "ULT-CARD-A5", "Ulotka Cardiomax A5 (op. 100 szt.)", "Druki", "Ulotka produktowa dla lekarzy kardiologów.", new BigDecimal("45.00"), 400),
                new Product(pharma, "ULT-DIAB-A5", "Ulotka Glucofit A5 (op. 100 szt.)", "Druki", "Ulotka produktowa – linia diabetologiczna.", new BigDecimal("45.00"), 350),
                new Product(pharma, "KAL-2027", "Kalendarz biurkowy 2027", "Gadżety", "Kalendarz z logo firmy, format poziomy.", new BigDecimal("18.50"), 600),
                new Product(pharma, "DLG-PREM", "Długopis premium z grawerem", "Gadżety", "Metalowy długopis w etui.", new BigDecimal("12.90"), 1500),
                new Product(pharma, "NOT-A5", "Notes A5 z logo", "Gadżety", "80 kartek, twarda okładka.", new BigDecimal("9.40"), 900),
                new Product(pharma, "ROLL-UP", "Roll-up konferencyjny 85×200", "Stoiska", "Z torbą transportową.", new BigDecimal("320.00"), 25),
                new Product(pharma, "STAND-LADA", "Lada promocyjna składana", "Stoiska", "Lada z nadrukiem, montaż bez narzędzi.", new BigDecimal("890.00"), 6),
                new Product(pharma, "MODEL-SERCE", "Model anatomiczny serca", "Materiały edukacyjne", "Model 4-częściowy do rozmów z lekarzami.", new BigDecimal("210.00"), 40),
                new Product(pharma, "PLAKAT-NADC", "Plakat edukacyjny: nadciśnienie", "Materiały edukacyjne", "Do gabinetów lekarskich, format B2.", new BigDecimal("6.50"), 700),
                new Product(pharma, "TORBA-EKO", "Torba bawełniana z logo", "Gadżety", "Bawełna 180 g/m².", new BigDecimal("14.00"), 500)
        ));

        for (AppUser rep : List.of(rep1, rep2, rep3, rep4)) {
            budgetService.allocate(new CurrentUser(admin), rep.getId(), new BigDecimal("5000.00"), "Budżet Q1");
        }

        // Przykładowe zamówienia w różnych statusach.
        PurchaseOrder o1 = orderService.placeOrder(new CurrentUser(rep1), Map.of(p.get(0).getId(), 5, p.get(3).getId(), 50), "Konferencja kardiologiczna w Gdańsku");
        orderService.approve(new CurrentUser(mgrN), o1.getId(), null);
        orderService.ship(new CurrentUser(admin), o1.getId());

        PurchaseOrder o2 = orderService.placeOrder(new CurrentUser(rep1), Map.of(p.get(5).getId(), 2), "Stoisko na sympozjum");
        orderService.approve(new CurrentUser(mgrN), o2.getId(), "OK");

        orderService.placeOrder(new CurrentUser(rep2), Map.of(p.get(2).getId(), 40, p.get(4).getId(), 40), "Wizyty w przychodniach");

        PurchaseOrder o4 = orderService.placeOrder(new CurrentUser(rep3), Map.of(p.get(6).getId(), 3), null);
        orderService.reject(new CurrentUser(mgrS), o4.getId(), "Za drogo – wystarczy jedna lada na region");

        PurchaseOrder o5 = orderService.placeOrder(new CurrentUser(rep3), Map.of(p.get(7).getId(), 4, p.get(8).getId(), 60), "Szkolenie dla lekarzy POZ");
        orderService.approve(new CurrentUser(mgrS), o5.getId(), null);
        orderService.ship(new CurrentUser(admin), o5.getId());

        orderService.placeOrder(new CurrentUser(rep4), Map.of(p.get(1).getId(), 8, p.get(9).getId(), 30), "Dzień cukrzycy");

        // ---------- Firma 2: tylko po to, by pokazać, że dane firm się nie mieszają ----------
        Company fmcg = companies.save(new Company("Napoje Test S.A.", "napoje-test"));
        AppUser fmcgAdmin = users.save(new AppUser(fmcg, "admin@napoje.demo", hash, "Olga Admin", Role.ADMIN, null));
        AppUser fmcgMgr = users.save(new AppUser(fmcg, "kierownik@napoje.demo", hash, "Robert Kierownik", Role.MANAGER, "Centrum"));
        AppUser fmcgRep = rep(fmcg, "handlowiec@napoje.demo", hash, "Adam Handlowiec", "Centrum", fmcgMgr);
        products.saveAll(List.of(
                new Product(fmcg, "LOD-MINI", "Lodówka ekspozycyjna mini", "Ekspozycja", null, new BigDecimal("1450.00"), 10),
                new Product(fmcg, "WOB-A1", "Wobbler półkowy", "POS", null, new BigDecimal("2.30"), 5000)
        ));
        budgetService.allocate(new CurrentUser(fmcgAdmin), fmcgRep.getId(), new BigDecimal("8000.00"), "Budżet startowy");
    }

    private AppUser rep(Company company, String email, String hash, String name, String region, AppUser manager) {
        AppUser rep = new AppUser(company, email, hash, name, Role.REP, region);
        rep.setManager(manager);
        return users.save(rep);
    }
}
