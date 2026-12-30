package com.flexcrm.backend.user.dto;

import com.flexcrm.backend.user.TenantRole;

import java.util.List;
import java.util.UUID;

public record TenantRoleResponse(
        UUID id,
        String roleKey,
        String title,
        String description,
        boolean defaultRole,
        List<String> permissionKeys
) {
    public static TenantRoleResponse from(TenantRole role) {
        return new TenantRoleResponse(
                role.getId(),
                role.getRoleKey(),
                role.getTitle(),
                role.getDescription(),
                role.isDefaultRole(),
                role.getPermissions().stream()
                        .map(permission -> permission.getPermissionKey())
                        .sorted()
                        .toList()
        );
    }
}
