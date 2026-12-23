package com.tpsd.taskmanager.security;

import com.tpsd.taskmanager.auth.User;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The authenticated user as Spring Security sees it. Controllers receive it through
 * {@code @AuthenticationPrincipal} and pass {@link #getId()} to the service layer, so every
 * task query can be scoped by owner (FR-6).
 */
public final class UserPrincipal implements UserDetails {

    private static final List<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    private final Long id;
    private final String username;
    private final String passwordHash;

    public UserPrincipal(Long id, String username, String passwordHash) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = Objects.requireNonNull(username, "username");
        this.passwordHash = passwordHash;
    }

    public static UserPrincipal from(User user) {
        return new UserPrincipal(user.getId(), user.getUsername(), user.getPasswordHash());
    }

    /** A principal rebuilt from a verified JWT: it never carries a password. */
    public static UserPrincipal fromToken(Long id, String username) {
        return new UserPrincipal(id, username, null);
    }

    public Long getId() {
        return id;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return AUTHORITIES;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof UserPrincipal other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "UserPrincipal[id=" + id + ", username=" + username + "]";
    }
}
