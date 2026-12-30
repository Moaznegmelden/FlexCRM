package com.flexcrm.backend.tenant.service;

import com.flexcrm.backend.crm.deal.DealPipelineStageProvisioningService;
import com.flexcrm.backend.exception.DuplicateTenantSlugException;
import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.service.TenantRoleProvisioningService;
import com.flexcrm.backend.tenant.settings.TenantSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantSettingsService tenantSettingsService;
    private final TenantRoleProvisioningService tenantRoleProvisioningService;
    private final DealPipelineStageProvisioningService dealPipelineStageProvisioningService;

    public TenantService(
            TenantRepository tenantRepository,
            TenantSettingsService tenantSettingsService,
            TenantRoleProvisioningService tenantRoleProvisioningService,
            DealPipelineStageProvisioningService dealPipelineStageProvisioningService) {
        this.tenantRepository = tenantRepository;
        this.tenantSettingsService = tenantSettingsService;
        this.tenantRoleProvisioningService = tenantRoleProvisioningService;
        this.dealPipelineStageProvisioningService = dealPipelineStageProvisioningService;
    }

    @Transactional
    public Tenant createTenant(String name, String slug) {

        // Validate company name
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Company name is required."
            );
        }

        name = name.trim();

        if (name.length() > 200) {
            throw new IllegalArgumentException(
                    "Company name cannot exceed 200 characters."
            );
        }

        // Normalize and validate slug
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException(
                    "Company slug is required."
            );
        }

        slug = slug.trim().toLowerCase(Locale.ROOT);

        if (!slug.matches("^[a-z0-9](?:[a-z0-9-]{1,98}[a-z0-9])$")) {
            throw new IllegalArgumentException(
                    "Slug must be 3-100 characters, contain only lowercase English letters, numbers, and hyphens, and cannot start or end with a hyphen."
            );
        }

        // Check whether slug already exists
        if (tenantRepository.findBySlug(slug).isPresent()) {
            throw new DuplicateTenantSlugException(
                    "This company slug is already in use."
            );
        }

        // Create tenant
        Tenant tenant = new Tenant();

        tenant.setId(UUID.randomUUID());
        tenant.setName(name);
        tenant.setSlug(slug);
        tenant.setStatus(TenantStatus.PENDING);

        LocalDateTime now = LocalDateTime.now(Clock.systemUTC());

        tenant.setCreatedAt(now);
        tenant.setUpdatedAt(now);

        // Save tenant
        Tenant savedTenant = tenantRepository.save(tenant);

        // Create default settings for the tenant
        tenantSettingsService.createDefaultSettings(savedTenant);

        // Copy editable role titles and permission grants for this tenant.
        tenantRoleProvisioningService.provisionDefaultRoles(savedTenant);
        dealPipelineStageProvisioningService.provisionDefaults(savedTenant);

        return savedTenant;
    }
}
