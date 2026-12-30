package com.flexcrm.backend.platform.dto;

import com.flexcrm.backend.tenant.TenantStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePlatformTenantStatusRequest(
        @NotNull(message = "Workspace status is required.")
        TenantStatus status
) {
}
