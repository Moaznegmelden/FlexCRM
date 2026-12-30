package com.flexcrm.backend.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SaveTenantRoleRequest(
        @NotBlank(message = "Role key is required.")
        @Size(max = 50, message = "Role key cannot exceed 50 characters.")
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_-]*$", message = "Role key may contain English letters, numbers, underscores, or hyphens.")
        String roleKey,

        @NotBlank(message = "Role title is required.")
        @Size(max = 100, message = "Role title cannot exceed 100 characters.")
        String title,

        @Size(max = 250, message = "Role description cannot exceed 250 characters.")
        String description,

        @NotNull(message = "Permissions are required.")
        Set<@NotBlank String> permissionKeys
) {
}
