package com.flexcrm.backend.security;

import com.flexcrm.backend.user.dto.LoginRequest;
import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.List;

public final class TenantLoginAuthenticationToken
        extends AbstractAuthenticationToken {

    private final String tenantSlug;
    private final String email;
    private String password;

    public TenantLoginAuthenticationToken(LoginRequest request) {
        super(List.of());
        this.tenantSlug = request.tenantSlug();
        this.email = request.email();
        this.password = request.password();
    }

    public String getTenantSlug() {
        return tenantSlug;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public Object getPrincipal() {
        return new LoginIdentity(tenantSlug, email);
    }

    @Override
    public Object getCredentials() {
        return password;
    }

    @Override
    public void eraseCredentials() {
        password = null;
        super.eraseCredentials();
    }

    public record LoginIdentity(String tenantSlug, String email) {
    }
}