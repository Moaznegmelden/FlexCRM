package com.flexcrm.backend.platform.dto;

import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;

import java.util.UUID;

public record PlatformTenantSummaryResponse(
        UUID id,
        String name,
        String slug,
        TenantStatus status
) {
    public static PlatformTenantSummaryResponse from(Tenant tenant) {
        return new PlatformTenantSummaryResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getStatus()
        );
    }
}
