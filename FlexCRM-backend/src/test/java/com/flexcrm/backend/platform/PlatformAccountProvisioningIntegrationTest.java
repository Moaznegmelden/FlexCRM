package com.flexcrm.backend.platform;

import com.flexcrm.backend.security.PlatformPrincipal;
import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import com.flexcrm.backend.tenant.service.TenantService;
import com.flexcrm.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlatformAccountProvisioningIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlatformUserRepository platformUserRepository;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private TenantSettingsRepository tenantSettingsRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldCreatePlatformStaffWithSelectedPermissions() throws Exception {
        String email = "platform-staff-" + UUID.randomUUID() + "@example.com";
        String requestBody = """
                {
                    "firstName": "Platform",
                    "lastName": "Staff",
                    "email": "%s",
                    "password": "StrongStaffPass123!",
                    "permissions": ["platform.companies.manage"]
                }
                """.formatted(email);

        try {
            mockMvc.perform(post("/api/platform/users")
                            .with(platformOwner("platform.users.manage"))
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.owner").value(false))
                    .andExpect(jsonPath("$.permissions.length()").value(1))
                    .andExpect(jsonPath("$.permissions[0]")
                            .value("platform.companies.manage"));
        } finally {
            platformUserRepository.findByEmailIgnoreCase(email)
                    .ifPresent(user -> platformUserRepository.deleteById(user.getId()));
        }
    }

    @Test
    void shouldListCompaniesAndConfiguredRolesForPlatformSupport() throws Exception {
        String slug = "platform-list-" + UUID.randomUUID();
        Tenant tenant = tenantService.createTenant("Platform List Test", slug);

        try {
            var tenantsResult = mockMvc.perform(get("/api/platform/tenants")
                            .with(platformOwner("platform.tenant-users.manage")))
                    .andExpect(status().isOk())
                    .andReturn();
            assertTrue(tenantsResult.getResponse().getContentAsString().contains(slug));

            mockMvc.perform(get("/api/platform/tenants/{tenantId}/roles", tenant.getId())
                            .with(platformOwner("platform.tenant-users.manage")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(3));
        } finally {
            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }

    @Test
    void shouldAllowPlatformOwnerToCreateTenantEmployeeForSupport() throws Exception {
        String slug = "platform-support-" + UUID.randomUUID();
        String email = "support-user-" + UUID.randomUUID() + "@example.com";
        Tenant tenant = tenantService.createTenant("Platform Support Test", slug);

        try {
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            String requestBody = """
                    {
                        "firstName": "Support",
                        "lastName": "Created",
                        "email": "%s",
                        "password": "StrongPass123!",
                        "roleKey": "SALES_REP"
                    }
                    """.formatted(email);

            mockMvc.perform(post("/api/platform/tenants/{tenantId}/users", tenant.getId())
                            .with(platformOwner("platform.tenant-users.manage"))
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tenantId").value(tenant.getId().toString()))
                    .andExpect(jsonPath("$.email").value(email));
        } finally {
            userRepository.findByTenantIdAndEmail(tenant.getId(), email)
                    .ifPresent(user -> userRepository.deleteById(user.getId()));
            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }

    private static RequestPostProcessor platformOwner(String permission) {
        List<String> permissions = List.of(
                "platform.companies.manage",
                "platform.modules.manage",
                "platform.users.manage",
                "platform.tenant-users.manage"
        );
        PlatformPrincipal principal = new PlatformPrincipal(
                "PLATFORM",
                UUID.randomUUID(),
                "Platform",
                "Owner",
                "owner@example.com",
                true,
                permissions
        );
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                List.of(new SimpleGrantedAuthority(permission))
        );
        return authentication(authentication);
    }
}
