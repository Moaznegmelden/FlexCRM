package com.flexcrm.backend.platform.dto;

import com.flexcrm.backend.user.TenantRole;

public record PlatformTenantRoleResponse(
        String roleKey,
        String title
) {
    public static PlatformTenantRoleResponse from(TenantRole role) {
        return new PlatformTenantRoleResponse(role.getRoleKey(), role.getTitle());
    }
}
