package com.supportdesk.security;

import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * The identity stored in the HTTP session after login. It carries the user's id, company id and role,
 * so every later request knows who is calling and which tenant they belong to,
 * WITHOUT trusting anything the browser sends.
 *
 * Serializable because sessions may be persisted. The password hash is wiped right after authentication.
 */
public class CustomUserDetails implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final Long companyId;
    private final String email;
    private final String displayName;
    private final Role role;
    private final boolean userActive;
    private final boolean companyActive;
    private String passwordHash;

    private CustomUserDetails(Long userId, Long companyId, String email, String displayName, Role role,
                              boolean userActive, boolean companyActive, String passwordHash) {
        this.userId = userId;
        this.companyId = companyId;
        this.email = email;
        this.displayName = displayName;
        this.role = role;
        this.userActive = userActive;
        this.companyActive = companyActive;
        this.passwordHash = passwordHash;
    }

    /** The user's company must already be loaded. */
    public static CustomUserDetails from(User user) {
        return new CustomUserDetails(
                user.getId(),
                user.getCompany().getId(),
                user.getEmail(),
                user.getName(),
                user.getRole(),
                user.isActive(),
                user.getCompany().isActive(),
                user.getPasswordHash());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    public boolean isUserActive() {
        return userActive;
    }

    public boolean isCompanyActive() {
        return companyActive;
    }
}
