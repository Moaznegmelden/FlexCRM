package com.flexcrm.backend.user.dto;

import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record TenantUserSummaryResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String status,
        List<String> roleKeys,
        List<String> roleTitles,
        LocalDateTime createdAt
) {
    public static TenantUserSummaryResponse from(User user) {
        List<TenantRole> roles = user.getTenantRoles() == null
                ? List.of()
                : user.getTenantRoles().stream().toList();

        return new TenantUserSummaryResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getStatus(),
                roles.stream().map(TenantRole::getRoleKey).sorted().toList(),
                roles.stream().map(TenantRole::getTitle).sorted().toList(),
                user.getCreatedAt()
        );
    }
}
