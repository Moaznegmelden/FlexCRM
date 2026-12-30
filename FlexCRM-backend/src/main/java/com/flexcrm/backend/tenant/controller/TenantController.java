package com.flexcrm.backend.tenant.controller;

import com.flexcrm.backend.tenant.dto.CreateTenantRequest;
import com.flexcrm.backend.tenant.dto.TenantResponse;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {


    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse createTenant(
            @Valid @RequestBody CreateTenantRequest request
    ) {

        Tenant tenant = tenantService.createTenant(
                request.getName(),
                request.getSlug()
        );

        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getStatus(),
                tenant.getCreatedAt(),
                tenant.getUpdatedAt()
        );
    }


}
