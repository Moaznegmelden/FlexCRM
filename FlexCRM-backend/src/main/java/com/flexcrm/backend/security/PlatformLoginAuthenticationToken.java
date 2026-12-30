package com.flexcrm.backend.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.List;

public final class PlatformLoginAuthenticationToken
        extends AbstractAuthenticationToken {

    private final String email;
    private String password;

    public PlatformLoginAuthenticationToken(String email, String password) {
        super(List.of());
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public Object getPrincipal() {
        return email;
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
}
