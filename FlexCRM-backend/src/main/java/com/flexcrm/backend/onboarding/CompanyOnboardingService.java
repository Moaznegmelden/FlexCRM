package com.flexcrm.backend.onboarding;

import com.flexcrm.backend.onboarding.dto.CompanyOnboardingRequest;
import com.flexcrm.backend.onboarding.dto.CompanyOnboardingResponse;
import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.service.TenantService;
import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.TenantRoleRepository;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyOnboardingService {

    private static final String INITIAL_OWNER_ROLE_KEY = "ADMIN";

    private final TenantService tenantService;
    private final TenantRepository tenantRepository;
    private final TenantRoleRepository tenantRoleRepository;
    private final UserService userService;

    public CompanyOnboardingService(
            TenantService tenantService,
            TenantRepository tenantRepository,
            TenantRoleRepository tenantRoleRepository,
            UserService userService
    ) {
        this.tenantService = tenantService;
        this.tenantRepository = tenantRepository;
        this.tenantRoleRepository = tenantRoleRepository;
        this.userService = userService;
    }

    @Transactional
    public CompanyOnboardingResponse onboard(CompanyOnboardingRequest request) {
        Tenant tenant = tenantService.createTenant(
                request.companyName(),
                request.tenantSlug()
        );
        tenant.setStatus(TenantStatus.ACTIVE);
        tenant = tenantRepository.save(tenant);

        TenantRole ownerRole = tenantRoleRepository
                .findByTenant_IdAndRoleKey(tenant.getId(), INITIAL_OWNER_ROLE_KEY)
                .orElseThrow(() -> new IllegalStateException(
                        "The default administrator role was not provisioned."
                ));

        User owner = userService.registerUser(
                tenant.getId(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                INITIAL_OWNER_ROLE_KEY
        );

        return CompanyOnboardingResponse.from(tenant, owner, ownerRole);
    }
}
