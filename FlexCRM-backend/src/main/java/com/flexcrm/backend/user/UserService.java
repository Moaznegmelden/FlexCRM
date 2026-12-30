package com.flexcrm.backend.user;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.TenantRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.flexcrm.backend.tenant.TenantStatus;

import java.time.LocalDateTime;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final RoleRepository roleRepository;
    private final TenantRoleRepository tenantRoleRepository;

    public UserService(
            UserRepository userRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            RoleRepository roleRepository,
            TenantRoleRepository tenantRoleRepository
    ) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = Clock.systemUTC();
        this.roleRepository = roleRepository;
        this.tenantRoleRepository = tenantRoleRepository;
    }

    @Transactional
    public User registerUser(
            UUID tenantId,
            String firstName,
            String lastName,
            String email,
            String rawPassword
    ) {
        return registerUser(
                tenantId,
                firstName,
                lastName,
                email,
                rawPassword,
                "SALES_REP"
        );
    }

    @Transactional
    public User registerUser(
            UUID tenantId,
            String firstName,
            String lastName,
            String email,
            String rawPassword,
            String roleKey
    ) {
        if (tenantId == null) {
            throw new IllegalArgumentException("Tenant ID is required.");
        }

        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("First name is required.");
        }

        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Last name is required.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Tenant not found.")
                );

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Registration is not allowed for this tenant."
            );
        }

        if (userRepository.existsByTenantIdAndEmail(
                tenantId,
                email.trim().toLowerCase(Locale.ROOT)
        )) {
            throw new IllegalArgumentException(
                    "This email is already registered for this tenant."
            );
        }

        LocalDateTime now = LocalDateTime.now(clock);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setTenant(tenant);
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setEmail(email.trim().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setStatus("ACTIVE");
        TenantRole tenantRole = tenantRoleRepository
                .findByTenant_IdAndRoleKey(tenantId, roleKey)
                .orElseThrow(() -> new IllegalStateException(
                        "Tenant role was not provisioned: " + roleKey
                ));

        roleRepository.findByName(roleKey).ifPresent(user.getRoles()::add);
        user.getTenantRoles().add(tenantRole);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<User> listUsersForTenant(UUID tenantId) {
        return userRepository.findAllByTenant_IdOrderByCreatedAtDesc(tenantId);
    }
}
