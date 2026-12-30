package com.flexcrm.backend.user;

import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.user.dto.PermissionOptionResponse;
import com.flexcrm.backend.user.dto.SaveTenantRoleRequest;
import com.flexcrm.backend.user.dto.TenantRoleResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tenant")
public class TenantRoleController {

    private final TenantRoleManagementService roleManagementService;

    public TenantRoleController(TenantRoleManagementService roleManagementService) {
        this.roleManagementService = roleManagementService;
    }

    @GetMapping("/roles")
    public List<TenantRoleResponse> listRoles(
            @AuthenticationPrincipal FlexCrmPrincipal principal
    ) {
        return roleManagementService.listRoles(principal.tenantId());
    }

    @GetMapping("/permissions")
    public List<PermissionOptionResponse> listPermissions() {
        return roleManagementService.listPermissions();
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public TenantRoleResponse createRole(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @Valid @RequestBody SaveTenantRoleRequest request
    ) {
        return roleManagementService.createRole(principal.tenantId(), request);
    }

    @PutMapping("/roles/{roleKey}")
    public TenantRoleResponse updateRole(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable String roleKey,
            @Valid @RequestBody SaveTenantRoleRequest request
    ) {
        return roleManagementService.updateRole(principal.tenantId(), roleKey, request);
    }
}
