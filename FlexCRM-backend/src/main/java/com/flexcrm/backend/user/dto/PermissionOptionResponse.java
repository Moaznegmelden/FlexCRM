package com.flexcrm.backend.user.dto;

import com.flexcrm.backend.security.Permission;

public record PermissionOptionResponse(String key, String description) {
    public static PermissionOptionResponse from(Permission permission) {
        return new PermissionOptionResponse(
                permission.getPermissionKey(),
                permission.getDescription()
        );
    }
}
