package com.flexcrm.backend.tenant.service;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.Role;
import com.flexcrm.backend.user.RoleRepository;
import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.TenantRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.UUID;

@Service
public class TenantRoleProvisioningService {

    private final RoleRepository roleRepository;
    private final TenantRoleRepository tenantRoleRepository;
    private final Clock clock = Clock.systemUTC();

    public TenantRoleProvisioningService(
            RoleRepository roleRepository,
            TenantRoleRepository tenantRoleRepository
    ) {
        this.roleRepository = roleRepository;
        this.tenantRoleRepository = tenantRoleRepository;
    }

    @Transactional
    public void provisionDefaultRoles(Tenant tenant) {
        LocalDateTime now = LocalDateTime.now(clock);

        for (Role template : roleRepository.findAllWithPermissions()) {
            TenantRole tenantRole = new TenantRole();
            tenantRole.setId(UUID.randomUUID());
            tenantRole.setTenant(tenant);
            tenantRole.setRoleKey(template.getName());
            tenantRole.setTitle(template.getDisplayTitle());
            tenantRole.setDescription(template.getDescription());
            tenantRole.setDefaultRole(true);
            tenantRole.setCreatedAt(now);
            tenantRole.setUpdatedAt(now);
            tenantRole.setPermissions(new HashSet<>(template.getPermissions()));
            tenantRoleRepository.save(tenantRole);
        }
    }
}
