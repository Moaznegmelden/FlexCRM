package com.flexcrm.backend.security;

import com.flexcrm.backend.platform.PlatformAuthenticationService;
import com.flexcrm.backend.platform.PlatformUser;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.stream.Stream;

@Component
public class PlatformLoginAuthenticationProvider implements AuthenticationProvider {

    private final PlatformAuthenticationService platformAuthenticationService;

    public PlatformLoginAuthenticationProvider(
            PlatformAuthenticationService platformAuthenticationService
    ) {
        this.platformAuthenticationService = platformAuthenticationService;
    }

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {
        if (!(authentication instanceof PlatformLoginAuthenticationToken token)) {
            return null;
        }

        String rawPassword = (String) token.getCredentials();
        PlatformUser user;
        try {
            user = platformAuthenticationService.authenticate(
                    token.getEmail(),
                    rawPassword
            );
        } finally {
            token.eraseCredentials();
        }

        PlatformPrincipal principal = PlatformPrincipal.from(user);
        var platformRole = principal.owner()
                ? "ROLE_PLATFORM_OWNER"
                : "ROLE_PLATFORM_STAFF";
        var authorities = Stream.concat(
                        Stream.of(platformRole),
                        principal.permissions().stream()
                )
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
        return PlatformLoginAuthenticationToken.class
                .isAssignableFrom(authentication);
    }
}
