package pl.marketingshop.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import pl.marketingshop.user.CurrentUser;

@Controller
public class HomeController {

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Strona startowa zależna od roli. */
    @GetMapping("/")
    public String home(@AuthenticationPrincipal CurrentUser me) {
        return "redirect:" + homePath(me);
    }

    static String homePath(CurrentUser me) {
        return switch (me.getRole()) {
            case REP -> "/catalog";
            case MANAGER -> "/approvals";
            case WAREHOUSE -> "/warehouse";
            case ADMIN -> "/reports";
        };
    }
}
