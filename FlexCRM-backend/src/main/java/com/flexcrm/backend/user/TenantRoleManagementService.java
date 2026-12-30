package com.flexcrm.backend.user;

import com.flexcrm.backend.security.Permission;
import com.flexcrm.backend.security.PermissionRepository;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.dto.PermissionOptionResponse;
import com.flexcrm.backend.user.dto.SaveTenantRoleRequest;
import com.flexcrm.backend.user.dto.TenantRoleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class TenantRoleManagementService {

    private static final String ADMIN_ROLE_KEY = "ADMIN";

    private final TenantRepository tenantRepository;
    private final TenantRoleRepository tenantRoleRepository;
    private final PermissionRepository permissionRepository;
    private final Clock clock = Clock.systemUTC();

    public TenantRoleManagementService(
            TenantRepository tenantRepository,
            TenantRoleRepository tenantRoleRepository,
            PermissionRepository permissionRepository
    ) {
        this.tenantRepository = tenantRepository;
        this.tenantRoleRepository = tenantRoleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional(readOnly = true)
    public List<TenantRoleResponse> listRoles(UUID tenantId) {
        return tenantRoleRepository.findAllByTenant_IdOrderByTitleAsc(tenantId).stream()
                .map(TenantRoleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionOptionResponse> listPermissions() {
        return permissionRepository.findAllByOrderByPermissionKeyAsc().stream()
                .map(PermissionOptionResponse::from)
                .toList();
    }

    @Transactional
    public TenantRoleResponse createRole(UUID tenantId, SaveTenantRoleRequest request) {
        String roleKey = normalizeRoleKey(request.roleKey());
        if (ADMIN_ROLE_KEY.equals(roleKey)) {
            throw new IllegalArgumentException("The Administrator role is reserved and cannot be created again.");
        }
        if (tenantRoleRepository.existsByTenant_IdAndRoleKey(tenantId, roleKey)) {
            throw new IllegalArgumentException("This role key is already in use for this company.");
        }

        TenantRole role = new TenantRole();
        role.setId(UUID.randomUUID());
        role.setTenant(tenantRepository.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Company workspace was not found.")));
        role.setRoleKey(roleKey);
        role.setDefaultRole(false);
        role.setCreatedAt(LocalDateTime.now(clock));
        applyChanges(tenantId, role, request);
        return TenantRoleResponse.from(tenantRoleRepository.save(role));
    }

    @Transactional
    public TenantRoleResponse updateRole(
            UUID tenantId,
            String existingRoleKey,
            SaveTenantRoleRequest request
    ) {
        String roleKey = normalizeRoleKey(existingRoleKey);
        if (ADMIN_ROLE_KEY.equals(roleKey)) {
            throw new IllegalArgumentException("The Administrator role always keeps full workspace access.");
        }

        TenantRole role = tenantRoleRepository.findByTenant_IdAndRoleKey(tenantId, roleKey)
                .orElseThrow(() -> new IllegalArgumentException("Company role was not found."));
        applyChanges(tenantId, role, request);
        return TenantRoleResponse.from(tenantRoleRepository.save(role));
    }

    private void applyChanges(UUID tenantId, TenantRole role, SaveTenantRoleRequest request) {
        String title = request.title().trim();
        if (!title.equalsIgnoreCase(role.getTitle())
                && tenantRoleRepository.existsByTenant_IdAndTitleIgnoreCase(tenantId, title)) {
            throw new IllegalArgumentException("A role with this title already exists for this company.");
        }

        Set<String> requestedKeys = request.permissionKeys().stream()
                .map(String::trim)
                .filter(key -> !key.isEmpty())
                .collect(java.util.stream.Collectors.toSet());
        List<Permission> permissions = requestedKeys.isEmpty()
                ? List.of()
                : permissionRepository.findAllByPermissionKeyIn(requestedKeys);
        if (permissions.size() != requestedKeys.size()) {
            throw new IllegalArgumentException("One or more selected permissions are not available.");
        }

        role.setTitle(title);
        role.setDescription(request.description() == null || request.description().isBlank()
                ? null
                : request.description().trim());
        role.setPermissions(new HashSet<>(permissions));
        role.setUpdatedAt(LocalDateTime.now(clock));
    }

    private String normalizeRoleKey(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role key is required.");
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
