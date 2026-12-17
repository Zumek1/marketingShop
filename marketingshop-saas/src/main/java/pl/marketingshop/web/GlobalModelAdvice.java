package pl.marketingshop.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pl.marketingshop.user.AppUserRepository;
import pl.marketingshop.user.CurrentUser;
import pl.marketingshop.user.Role;

import java.math.BigDecimal;

@ControllerAdvice
public class GlobalModelAdvice {

    private final Cart cart;
    private final AppUserRepository users;

    public GlobalModelAdvice(Cart cart, AppUserRepository users) {
        this.cart = cart;
        this.users = users;
    }

    @ModelAttribute("me")
    public CurrentUser me(@AuthenticationPrincipal CurrentUser me) {
        return me;
    }

    @ModelAttribute("cartCount")
    public int cartCount(@AuthenticationPrincipal CurrentUser me) {
        return me != null && me.getRole() == Role.REP ? cart.getCount() : 0;
    }

    /** Aktualny budżet zawsze z bazy (dane w sesji logowania mogłyby być nieaktualne). */
    @ModelAttribute("myBudget")
    public BigDecimal myBudget(@AuthenticationPrincipal CurrentUser me) {
        if (me == null || me.getRole() != Role.REP) {
            return null;
        }
        return users.findById(me.getId()).map(u -> u.getBudget()).orElse(BigDecimal.ZERO);
    }
}
