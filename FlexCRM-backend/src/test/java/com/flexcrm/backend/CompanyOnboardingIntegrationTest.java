package com.flexcrm.backend;

import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.user.TenantRole;
import com.flexcrm.backend.user.TenantRoleRepository;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CompanyOnboardingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private TenantSettingsRepository tenantSettingsRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private TenantRoleRepository tenantRoleRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldCreateCompanyOwnerAndSessionFromOnboardingFlow() throws Exception {
        String slug = "onboard-" + UUID.randomUUID().toString().substring(0, 8);
        String email = "owner-" + UUID.randomUUID() + "@example.com";
        String otherSlug = "onboard-other-" + UUID.randomUUID().toString().substring(0, 8);
        String otherEmail = "owner-other-" + UUID.randomUUID() + "@example.com";
        String requestBody = """
                {
                    "companyName": "Northwind Test Company",
                    "tenantSlug": "%s",
                    "firstName": "Mona",
                    "lastName": "Hassan",
                    "email": "%s",
                    "password": "StrongPass123!"
                }
                """.formatted(slug, email);

        Tenant tenant = null;
        User owner = null;
        Tenant otherTenant = null;
        User otherOwner = null;

        try {
            mockMvc.perform(
                            post("/api/onboarding")
                                    .with(user("platform-owner")
                                            .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("platform.companies.manage")))
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(requestBody)
                    )
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.companyName").value("Northwind Test Company"))
                    .andExpect(jsonPath("$.tenantSlug").value(slug))
                    .andExpect(jsonPath("$.firstName").value("Mona"))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.initialRoleTitle").value("Administrator"))
                    .andExpect(jsonPath("$.password").doesNotExist())
                    .andReturn();

            tenant = tenantRepository.findBySlug(slug).orElseThrow();
            UUID tenantId = tenant.getId();
            owner = userRepository.findByTenantIdAndEmail(tenantId, email)
                    .orElseThrow();

            assertEquals(TenantStatus.ACTIVE, tenant.getStatus());
            assertTrue(tenantSettingsRepository.findById(tenant.getId()).isPresent());
            assertNotEquals("StrongPass123!", owner.getPasswordHash());
            assertEquals(3, tenantRoleRepository.findAllByTenant_Id(tenantId).size());

            TenantRole ownerRole = tenantRoleRepository
                    .findByTenant_IdAndRoleKey(tenantId, "ADMIN")
                    .orElseThrow();
            owner = userRepository.findWithTenantRolesById(owner.getId()).orElseThrow();
            assertTrue(owner.getTenantRoles().stream()
                    .anyMatch(role -> role.getRoleKey().equals("ADMIN")));
            assertTrue(ownerRole.getPermissions().stream()
                    .anyMatch(permission -> permission.getPermissionKey().equals("dashboard.read")));

            String loginBody = """
                    {
                        "tenantSlug": "%s",
                        "email": "%s",
                        "password": "StrongPass123!"
                    }
                    """.formatted(slug, email);

            MvcResult loginResult = mockMvc.perform(
                            post("/api/auth/login")
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(loginBody)
                    )
                    .andExpect(status().isOk())
                    .andReturn();

            MockHttpSession session = (MockHttpSession)
                    loginResult.getRequest().getSession(false);
            assertNotNull(session, "Successful login should create a session.");

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantName").value("Northwind Test Company"))
                    .andExpect(jsonPath("$.tenantSlug").value(slug))
                    .andExpect(jsonPath("$.firstName").value("Mona"))
                    .andExpect(jsonPath("$.lastName").value("Hassan"))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.roleTitles[0]").value("Administrator"))
                    .andExpect(jsonPath("$.permissions").isArray())
                    .andExpect(jsonPath("$.permissions").value(
                            org.hamcrest.Matchers.hasItem("dashboard.read")));

            String leadRequest = """
                    {
                        "firstName": "Nour",
                        "lastName": "Ali",
                        "email": "nour@example.com",
                        "companyName": "Northwind Prospect",
                        "phone": "+201000000000",
                        "source": "Website"
                    }
                    """;

            mockMvc.perform(post("/api/leads")
                            .session(session)
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(leadRequest))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.firstName").value("Nour"))
                    .andExpect(jsonPath("$.email").value("nour@example.com"));

            mockMvc.perform(get("/api/leads").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].companyName").value("Northwind Prospect"));

            mockMvc.perform(get("/api/dashboard/overview").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.leadsTotal").value(1));

            String otherCompanyRequest = """
                    {
                        "companyName": "Second Test Company",
                        "tenantSlug": "%s",
                        "firstName": "Omar",
                        "lastName": "Sameh",
                        "email": "%s",
                        "password": "StrongPass123!"
                    }
                    """.formatted(otherSlug, otherEmail);

            mockMvc.perform(post("/api/onboarding")
                            .with(user("platform-owner")
                                    .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("platform.companies.manage")))
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(otherCompanyRequest))
                    .andExpect(status().isCreated());

            otherTenant = tenantRepository.findBySlug(otherSlug).orElseThrow();
            otherOwner = userRepository.findByTenantIdAndEmail(otherTenant.getId(), otherEmail)
                    .orElseThrow();

            String otherLoginRequest = """
                    {
                        "tenantSlug": "%s",
                        "email": "%s",
                        "password": "StrongPass123!"
                    }
                    """.formatted(otherSlug, otherEmail);
            MvcResult otherLoginResult = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(otherLoginRequest))
                    .andExpect(status().isOk())
                    .andReturn();
            MockHttpSession otherSession = (MockHttpSession)
                    otherLoginResult.getRequest().getSession(false);
            assertNotNull(otherSession);

            mockMvc.perform(get("/api/leads").session(otherSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isEmpty());
            mockMvc.perform(get("/api/dashboard/overview").session(otherSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.leadsTotal").value(0));
        } finally {
            if (otherTenant != null) {
                leadRepository.deleteAllByTenant_Id(otherTenant.getId());
                if (otherOwner != null) {
                    userRepository.deleteById(otherOwner.getId());
                }
                tenantSettingsRepository.deleteById(otherTenant.getId());
                tenantRepository.deleteById(otherTenant.getId());
            }
            if (tenant != null) {
                leadRepository.deleteAllByTenant_Id(tenant.getId());
                if (owner != null) {
                    userRepository.deleteById(owner.getId());
                }
                tenantSettingsRepository.deleteById(tenant.getId());
                tenantRepository.deleteById(tenant.getId());
            }
        }
    }
}
