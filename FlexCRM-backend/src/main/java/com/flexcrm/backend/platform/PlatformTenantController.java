package com.flexcrm.backend.platform;

import com.flexcrm.backend.platform.dto.PlatformTenantRoleResponse;
import com.flexcrm.backend.platform.dto.PlatformTenantSummaryResponse;
import com.flexcrm.backend.platform.dto.UpdatePlatformTenantStatusRequest;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.TenantRoleRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.time.Clock;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/platform/tenants")
public class PlatformTenantController {

    private final TenantRepository tenantRepository;
    private final TenantRoleRepository tenantRoleRepository;

    public PlatformTenantController(
            TenantRepository tenantRepository,
            TenantRoleRepository tenantRoleRepository
    ) {
        this.tenantRepository = tenantRepository;
        this.tenantRoleRepository = tenantRoleRepository;
    }

    @GetMapping
    public List<PlatformTenantSummaryResponse> listTenants() {
        return tenantRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(PlatformTenantSummaryResponse::from)
                .toList();
    }

    @GetMapping("/{tenantId}/roles")
    public List<PlatformTenantRoleResponse> listTenantRoles(
            @PathVariable UUID tenantId
    ) {
        return tenantRoleRepository.findAllByTenant_Id(tenantId).stream()
                .map(PlatformTenantRoleResponse::from)
                .toList();
    }

    @PutMapping("/{tenantId}/status")
    public PlatformTenantSummaryResponse updateStatus(
            @PathVariable UUID tenantId,
            @Valid @RequestBody UpdatePlatformTenantStatusRequest request
    ) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Company workspace was not found."));
        tenant.setStatus(request.status());
        tenant.setUpdatedAt(LocalDateTime.now(Clock.systemUTC()));
        return PlatformTenantSummaryResponse.from(tenantRepository.save(tenant));
    }
}
