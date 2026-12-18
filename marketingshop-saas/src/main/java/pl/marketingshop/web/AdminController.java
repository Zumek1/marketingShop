package pl.marketingshop.web;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.marketingshop.budget.BudgetService;
import pl.marketingshop.budget.BudgetTransactionRepository;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.notification.EmailLogRepository;
import pl.marketingshop.notification.MailProperties;
import pl.marketingshop.order.OrderException;
import pl.marketingshop.tenant.CompanyRepository;
import pl.marketingshop.user.AppUser;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;

/** Panel administratora firmy: katalog produktów, użytkownicy i budżety. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductRepository products;
    private final AppUserRepository users;
    private final CompanyRepository companies;
    private final BudgetService budgetService;
    private final BudgetTransactionRepository budgetTransactions;
    private final PasswordEncoder passwordEncoder;
    private final EmailLogRepository emailLogs;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties mailProperties;

    public AdminController(ProductRepository products, AppUserRepository users, CompanyRepository companies,
                           BudgetService budgetService, BudgetTransactionRepository budgetTransactions,
                           PasswordEncoder passwordEncoder, EmailLogRepository emailLogs,
                           ObjectProvider<JavaMailSender> mailSender, MailProperties mailProperties) {
        this.emailLogs = emailLogs;
        this.mailSender = mailSender;
        this.mailProperties = mailProperties;
        this.products = products;
        this.users = users;
        this.companies = companies;
        this.budgetService = budgetService;
        this.budgetTransactions = budgetTransactions;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------- Produkty ----------

    @GetMapping("/products")
    public String products(@AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("products", products.findByCompanyIdOrderByName(me.getCompanyId()));
        return "admin/products";
    }

    @GetMapping({"/products/new", "/products/{id}"})
    public String productForm(@AuthenticationPrincipal CurrentUser me, @PathVariable(required = false) Long id,
                              Model model) {
        model.addAttribute("product", id == null ? null
                : products.findByIdAndCompanyId(id, me.getCompanyId()).orElseThrow());
        return "admin/product-form";
    }

    @PostMapping("/products")
    @Transactional
    public String saveProduct(@AuthenticationPrincipal CurrentUser me,
                              @RequestParam(required = false) Long id,
                              @RequestParam String sku, @RequestParam String name,
                              @RequestParam(required = false) String category,
                              @RequestParam(required = false) String description,
                              @RequestParam BigDecimal price, @RequestParam int stock,
                              @RequestParam(defaultValue = "false") boolean active,
                              RedirectAttributes ra) {
        if (sku.isBlank() || name.isBlank() || price.signum() < 0 || stock < 0) {
            ra.addFlashAttribute("error", "Uzupełnij poprawnie SKU, nazwę, cenę (≥ 0) i stan (≥ 0)");
            return "redirect:/admin/products" + (id == null ? "/new" : "/" + id);
        }
        if (id == null) {
            Product product = new Product(companies.getReferenceById(me.getCompanyId()), sku.trim(), name.trim(),
                    category, description, price, stock);
            product.update(sku.trim(), name.trim(), category, description, price, stock, active);
            products.save(product);
        } else {
            products.findByIdAndCompanyId(id, me.getCompanyId()).orElseThrow()
                    .update(sku.trim(), name.trim(), category, description, price, stock, active);
        }
        ra.addFlashAttribute("success", "Zapisano produkt " + name);
        return "redirect:/admin/products";
    }

    // ---------- Użytkownicy i budżety ----------

    @GetMapping("/users")
    public String users(@AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("users", users.findByCompanyIdOrderByFullName(me.getCompanyId()));
        model.addAttribute("managers", users.findByCompanyIdAndRoleOrderByFullName(me.getCompanyId(), Role.MANAGER));
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/users")
    @Transactional
    public String createUser(@AuthenticationPrincipal CurrentUser me,
                             @RequestParam String fullName, @RequestParam String email,
                             @RequestParam Role role, @RequestParam(required = false) String region,
                             @RequestParam(required = false) Long managerId,
                             @RequestParam String password, RedirectAttributes ra) {
        if (fullName.isBlank() || !email.contains("@") || password.length() < 8) {
            ra.addFlashAttribute("error", "Podaj imię i nazwisko, poprawny e-mail i hasło (min. 8 znaków)");
            return "redirect:/admin/users";
        }
        if (users.findByEmailIgnoreCase(email.trim()).isPresent()) {
            ra.addFlashAttribute("error", "Użytkownik z tym adresem e-mail już istnieje");
            return "redirect:/admin/users";
        }
        AppUser user = new AppUser(companies.getReferenceById(me.getCompanyId()), email.trim().toLowerCase(),
                passwordEncoder.encode(password), fullName.trim(), role, region);
        if (managerId != null) {
            user.setManager(users.findByIdAndCompanyId(managerId, me.getCompanyId()).orElseThrow());
        }
        users.save(user);
        ra.addFlashAttribute("success", "Dodano użytkownika " + fullName);
        return "redirect:/admin/users";
    }

    @GetMapping("/users/{id}")
    public String userDetails(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, Model model) {
        model.addAttribute("user", users.findByIdAndCompanyId(id, me.getCompanyId()).orElseThrow());
        model.addAttribute("history",
                budgetTransactions.findByCompanyIdAndUserIdOrderByCreatedAtDescIdDesc(me.getCompanyId(), id));
        return "admin/user";
    }

    @PostMapping("/users/{id}/budget")
    public String allocate(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
                           @RequestParam BigDecimal amount, @RequestParam(required = false) String note,
                           RedirectAttributes ra) {
        try {
            budgetService.allocate(me, id, amount, note);
            ra.addFlashAttribute("success", "Zmieniono budżet o " + amount + " zł");
        } catch (OrderException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    // ---------- Powiadomienia e-mail ----------

    @GetMapping("/emails")
    public String emails(@AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("emails", emailLogs.findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(me.getCompanyId()));
        model.addAttribute("smtp", mailSender.getIfAvailable() != null);
        model.addAttribute("redirectTo", mailProperties.redirectTo());
        return "admin/emails";
    }

    @GetMapping("/emails/{id}")
    public String email(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id, Model model) {
        model.addAttribute("email", emailLogs.findByIdAndCompanyId(id, me.getCompanyId()).orElseThrow());
        return "admin/email";
    }
}
