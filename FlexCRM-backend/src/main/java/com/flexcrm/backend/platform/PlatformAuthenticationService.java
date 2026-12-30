package com.flexcrm.backend.platform;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class PlatformAuthenticationService {

    private static final String INVALID_CREDENTIALS = "Invalid credentials.";

    private final PlatformUserRepository platformUserRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformAuthenticationService(
            PlatformUserRepository platformUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.platformUserRepository = platformUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PlatformUser authenticate(String email, String rawPassword) {
        if (email == null || email.isBlank()
                || rawPassword == null || rawPassword.isBlank()) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        PlatformUser user = platformUserRepository
                .findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BadCredentialsException(INVALID_CREDENTIALS));

        boolean userIsActive = "ACTIVE".equals(user.getStatus());
        boolean passwordMatches =
                passwordEncoder.matches(rawPassword, user.getPasswordHash());
        if (!userIsActive || !passwordMatches) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }
        return user;
    }
}
