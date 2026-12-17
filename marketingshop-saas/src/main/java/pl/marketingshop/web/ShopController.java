package pl.marketingshop.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.marketingshop.catalog.Product;
import pl.marketingshop.catalog.ProductRepository;
import pl.marketingshop.order.OrderException;
import pl.marketingshop.order.OrderService;
import pl.marketingshop.order.PurchaseOrder;
import pl.marketingshop.user.CurrentUser;

import java.math.BigDecimal;
import java.util.*;

/** Katalog, koszyk i składanie zamówień (przedstawiciel). */
@Controller
public class ShopController {

    public record CartLine(Product product, int quantity, BigDecimal lineTotal) {
    }

    private final ProductRepository products;
    private final OrderService orderService;
    private final Cart cart;

    public ShopController(ProductRepository products, OrderService orderService, Cart cart) {
        this.products = products;
        this.orderService = orderService;
        this.cart = cart;
    }

    @GetMapping("/catalog")
    public String catalog(@AuthenticationPrincipal CurrentUser me,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) String q,
                          Model model) {
        List<Product> all = products.findByCompanyIdAndActiveTrueOrderByName(me.getCompanyId());
        Set<String> categories = new TreeSet<>();
        all.forEach(p -> { if (p.getCategory() != null) categories.add(p.getCategory()); });
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Product> filtered = all.stream()
                .filter(p -> category == null || category.isBlank() || category.equals(p.getCategory()))
                .filter(p -> query.isEmpty() || p.getName().toLowerCase(Locale.ROOT).contains(query)
                        || p.getSku().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        model.addAttribute("products", filtered);
        model.addAttribute("categories", categories);
        model.addAttribute("category", category);
        model.addAttribute("q", q);
        return "catalog";
    }

    @PostMapping("/cart/add")
    public String add(@AuthenticationPrincipal CurrentUser me, @RequestParam Long productId,
                      @RequestParam int quantity, RedirectAttributes ra,
                      @RequestHeader(value = "Referer", required = false) String referer) {
        Optional<Product> product = products.findByIdAndCompanyId(productId, me.getCompanyId());
        if (product.isEmpty() || quantity <= 0) {
            ra.addFlashAttribute("error", "Nieprawidłowy produkt lub ilość");
        } else if (cart.getItems().getOrDefault(productId, 0) + quantity > product.get().getStock()) {
            ra.addFlashAttribute("error", "Brak wystarczającej ilości na magazynie: " + product.get().getName());
        } else {
            cart.add(productId, quantity);
            ra.addFlashAttribute("success", "Dodano do koszyka: " + product.get().getName() + " × " + quantity);
        }
        return "redirect:" + safeReferer(referer, "/catalog");
    }

    @GetMapping("/cart")
    public String cart(@AuthenticationPrincipal CurrentUser me, Model model) {
        List<CartLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> e : cart.getItems().entrySet()) {
            Optional<Product> p = products.findByIdAndCompanyId(e.getKey(), me.getCompanyId());
            if (p.isEmpty()) {
                continue;
            }
            BigDecimal lineTotal = p.get().getPrice().multiply(BigDecimal.valueOf(e.getValue()));
            lines.add(new CartLine(p.get(), e.getValue(), lineTotal));
            total = total.add(lineTotal);
        }
        model.addAttribute("lines", lines);
        model.addAttribute("total", total);
        return "cart";
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam Long productId, @RequestParam int quantity) {
        cart.set(productId, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long productId) {
        cart.remove(productId);
        return "redirect:/cart";
    }

    @PostMapping("/cart/checkout")
    public String checkout(@AuthenticationPrincipal CurrentUser me, @RequestParam(required = false) String comment,
                           RedirectAttributes ra) {
        try {
            PurchaseOrder order = orderService.placeOrder(me, cart.getItems(), comment);
            cart.clear();
            ra.addFlashAttribute("success", "Złożono zamówienie " + order.getNumber() + ". Czeka na akceptację kierownika.");
            return "redirect:/orders/" + order.getId();
        } catch (OrderException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/cart";
        }
    }

    static String safeReferer(String referer, String fallback) {
        if (referer == null) {
            return fallback;
        }
        try {
            java.net.URI uri = java.net.URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//")) {
                return fallback;
            }
            return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
