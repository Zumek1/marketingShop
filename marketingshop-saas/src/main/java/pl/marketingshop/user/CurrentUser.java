package pl.marketingshop.user;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Zalogowany użytkownik wraz z identyfikatorem firmy (tenanta). */
public class CurrentUser implements UserDetails {

    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final String email;
    private final String fullName;
    private final Role role;
    private final String passwordHash;
    private final boolean active;

    public CurrentUser(AppUser user) {
        this.id = user.getId();
        this.companyId = user.getCompany().getId();
        this.companyName = user.getCompany().getName();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.role = user.getRole();
        this.passwordHash = user.getPasswordHash();
        this.active = user.isActive();
    }

    public Long getId() { return id; }
    public Long getCompanyId() { return companyId; }
    public String getCompanyName() { return companyName; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return active; }
}
