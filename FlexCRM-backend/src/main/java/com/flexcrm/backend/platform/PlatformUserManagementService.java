package com.flexcrm.backend.platform;

import com.flexcrm.backend.platform.dto.CreatePlatformUserRequest;
import com.flexcrm.backend.platform.dto.PlatformUserResponse;
import com.flexcrm.backend.security.PlatformPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class PlatformUserManagementService {

    private static final String MANAGE_PLATFORM_USERS = "platform.users.manage";
    private static final Set<String> PLATFORM_PERMISSIONS = Set.of(
            "platform.companies.manage",
            "platform.modules.manage",
            "platform.users.manage",
            "platform.tenant-users.manage"
    );

    private final PlatformUserRepository platformUserRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformUserManagementService(
            PlatformUserRepository platformUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.platformUserRepository = platformUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<PlatformUserResponse> listPlatformUsers(PlatformPrincipal actor) {
        requirePermission(actor, MANAGE_PLATFORM_USERS);
        return platformUserRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(PlatformUserResponse::from)
                .toList();
    }

    @Transactional
    public PlatformUserResponse createPlatformStaff(
            CreatePlatformUserRequest request,
            PlatformPrincipal actor
    ) {
        requirePermission(actor, MANAGE_PLATFORM_USERS);

        Set<String> requestedPermissions = Set.copyOf(request.permissions());
        if (!PLATFORM_PERMISSIONS.containsAll(requestedPermissions)) {
            throw new IllegalArgumentException(
                    "One or more Platform permissions are not recognized."
            );
        }
        if (!actor.owner() && !actor.permissions().containsAll(requestedPermissions)) {
            throw new AccessDeniedException(
                    "Platform Staff cannot grant permissions they do not have."
            );
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (platformUserRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "A Platform account with this email already exists."
            );
        }

        LocalDateTime now = LocalDateTime.now();
        PlatformUser staff = new PlatformUser();
        staff.setId(UUID.randomUUID());
        staff.setFirstName(request.firstName().trim());
        staff.setLastName(request.lastName().trim());
        staff.setEmail(normalizedEmail);
        staff.setPasswordHash(passwordEncoder.encode(request.password()));
        staff.setStatus("ACTIVE");
        staff.setOwner(false);
        staff.setPermissions(requestedPermissions);
        staff.setCreatedAt(now);
        staff.setUpdatedAt(now);

        return PlatformUserResponse.from(platformUserRepository.save(staff));
    }

    private void requirePermission(PlatformPrincipal actor, String permission) {
        if (actor == null || !actor.permissions().contains(permission)) {
            throw new AccessDeniedException("Missing Platform permission: " + permission);
        }
    }
}
