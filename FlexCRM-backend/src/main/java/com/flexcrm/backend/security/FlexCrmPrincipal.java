package com.flexcrm.backend.security;

import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.TenantRole;

import java.io.Serializable;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record FlexCrmPrincipal(
        String accountType,
        UUID userId,
        UUID tenantId,
        String tenantSlug,
        String tenantName,
        String firstName,
        String lastName,
        String email,
        List<String> roles,
        List<String> roleTitles,
        List<String> permissions
) implements Serializable {

    public static FlexCrmPrincipal from(User user) {
        Set<TenantRole> tenantRoles = user.getTenantRoles() == null
                ? Set.of()
                : user.getTenantRoles();

        return new FlexCrmPrincipal(
                "TENANT",
                user.getId(),
                user.getTenant().getId(),
                user.getTenant().getSlug(),
                user.getTenant().getName(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                tenantRoles.stream()
                        .map(role -> "ROLE_" + role.getRoleKey())
                        .sorted()
                        .toList(),
                tenantRoles.stream()
                        .map(TenantRole::getTitle)
                        .sorted()
                        .toList(),
                tenantRoles.stream()
                        .flatMap(role -> role.getPermissions().stream())
                        .map(permission -> permission.getPermissionKey())
                        .distinct()
                        .sorted()
                        .toList()
        );
    }
}
