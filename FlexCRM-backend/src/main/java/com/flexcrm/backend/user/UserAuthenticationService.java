package com.flexcrm.backend.user;

import com.flexcrm.backend.tenant.TenantStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserAuthenticationService {

    private static final String INVALID_CREDENTIALS =
            "Invalid tenant or credentials.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAuthenticationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User authenticate(
            String tenantSlug,
            String email,
            String rawPassword
    ) {
        if (tenantSlug == null || tenantSlug.isBlank()
                || email == null || email.isBlank()
                || rawPassword == null || rawPassword.isBlank()) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        String normalizedTenantSlug =
                tenantSlug.trim().toLowerCase(Locale.ROOT);
        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByTenant_SlugAndEmail(normalizedTenantSlug, normalizedEmail)
                .orElseThrow(() ->
                        new BadCredentialsException(INVALID_CREDENTIALS)
                );

        boolean tenantIsActive =
                user.getTenant().getStatus() == TenantStatus.ACTIVE;
        boolean userIsActive = "ACTIVE".equals(user.getStatus());
        boolean passwordMatches =
                passwordEncoder.matches(rawPassword, user.getPasswordHash());

        if (!tenantIsActive || !userIsActive || !passwordMatches) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        return user;
    }
}