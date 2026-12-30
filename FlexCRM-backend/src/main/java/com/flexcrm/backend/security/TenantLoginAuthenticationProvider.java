package com.flexcrm.backend.security;

import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserAuthenticationService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class TenantLoginAuthenticationProvider
        implements AuthenticationProvider {

    private final UserAuthenticationService userAuthenticationService;

    public TenantLoginAuthenticationProvider(
            UserAuthenticationService userAuthenticationService
    ) {
        this.userAuthenticationService = userAuthenticationService;
    }

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {
        if (!(authentication instanceof TenantLoginAuthenticationToken token)) {
            return null;
        }

        String rawPassword = (String) token.getCredentials();
        User user;

        try {
            user = userAuthenticationService.authenticate(
                    token.getTenantSlug(),
                    token.getEmail(),
                    rawPassword
            );
        } finally {
            token.eraseCredentials();
        }

        FlexCrmPrincipal principal = FlexCrmPrincipal.from(user);

        var authorities = java.util.stream.Stream.concat(
                        principal.roles().stream(),
                        principal.permissions().stream()
                )
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList();

        return UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                authorities
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return TenantLoginAuthenticationToken.class
                .isAssignableFrom(authentication);
    }
}
