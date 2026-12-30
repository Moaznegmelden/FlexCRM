package com.flexcrm.backend.platform;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class PlatformOwnerBootstrapService {

    private final PlatformUserRepository platformUserRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformOwnerBootstrapService(
            PlatformUserRepository platformUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.platformUserRepository = platformUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public boolean createFirstOwnerIfNeeded(
            boolean enabled,
            String firstName,
            String lastName,
            String email,
            String rawPassword
    ) {
        if (!enabled || platformUserRepository.existsByOwnerTrue()) {
            return false;
        }

        if (isBlank(firstName) || isBlank(lastName) || isBlank(email)
                || isBlank(rawPassword)) {
            throw new IllegalStateException(
                    "Platform owner bootstrap is enabled, but required account values are missing."
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (rawPassword.length() < 12) {
            throw new IllegalStateException(
                    "The initial Platform Owner password must be at least 12 characters."
            );
        }

        LocalDateTime now = LocalDateTime.now();
        PlatformUser owner = new PlatformUser();
        owner.setId(UUID.randomUUID());
        owner.setFirstName(firstName.trim());
        owner.setLastName(lastName.trim());
        owner.setEmail(normalizedEmail);
        owner.setPasswordHash(passwordEncoder.encode(rawPassword));
        owner.setStatus("ACTIVE");
        owner.setOwner(true);
        owner.setPermissions(java.util.Set.of(
                "platform.companies.manage",
                "platform.modules.manage",
                "platform.users.manage",
                "platform.tenant-users.manage"
        ));
        owner.setCreatedAt(now);
        owner.setUpdatedAt(now);
        platformUserRepository.save(owner);
        return true;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
