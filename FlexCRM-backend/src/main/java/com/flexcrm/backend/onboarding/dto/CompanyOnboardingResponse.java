package com.flexcrm.backend.onboarding.dto;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.User;

import java.time.LocalDateTime;
import java.util.UUID;

public record CompanyOnboardingResponse(
        UUID tenantId,
        String companyName,
        String tenantSlug,
        UUID ownerId,
        String firstName,
        String lastName,
        String email,
        String initialRoleTitle,
        LocalDateTime createdAt
) {
    public static CompanyOnboardingResponse from(
            Tenant tenant,
            User owner,
            TenantRole initialRole
    ) {
        return new CompanyOnboardingResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                owner.getId(),
                owner.getFirstName(),
                owner.getLastName(),
                owner.getEmail(),
                initialRole.getTitle(),
                tenant.getCreatedAt()
        );
    }
}
