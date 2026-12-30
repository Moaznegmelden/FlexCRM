package com.flexcrm.backend;

import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class CompanyEmployeeWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private TenantSettingsRepository tenantSettingsRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Test
    void shouldImplementCompanyCreateEmployeeAndEnforceSelectedRolePermissions() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String slug = "workflow-" + suffix.substring(0, 12);
        String adminEmail = "admin-" + suffix + "@example.com";
        String employeeEmail = "employee-" + suffix + "@example.com";
        String companyRequest = """
                {
                    "companyName": "Workflow Test Company",
                    "tenantSlug": "%s",
                    "firstName": "Company",
                    "lastName": "Admin",
                    "email": "%s",
                    "password": "StrongPass123!"
                }
                """.formatted(slug, adminEmail);

        Tenant tenant = null;
        User admin = null;
        User employee = null;

        try {
            mockMvc.perform(post("/api/onboarding")
                            .with(user("platform-owner").authorities(
                                    new SimpleGrantedAuthority("platform.companies.manage")))
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(companyRequest))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tenantSlug").value(slug))
                    .andExpect(jsonPath("$.initialRoleTitle").value("Administrator"));

            tenant = tenantRepository.findBySlug(slug).orElseThrow();

            String adminLogin = """
                    {"tenantSlug":"%s","email":"%s","password":"StrongPass123!"}
                    """.formatted(slug, adminEmail);
            MvcResult adminLoginResult = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(adminLogin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accountType").value("TENANT"))
                    .andExpect(jsonPath("$.permissions").value(
                            org.hamcrest.Matchers.hasItem("dashboard.read")))
                    .andExpect(jsonPath("$.permissions").value(
                            org.hamcrest.Matchers.hasItem("leads.read")))
                    .andExpect(jsonPath("$.permissions").value(
                            org.hamcrest.Matchers.hasItem("data.import-export")))
                    .andReturn();
            MockHttpSession adminSession = (MockHttpSession)
                    adminLoginResult.getRequest().getSession(false);
            assertNotNull(adminSession);

            mockMvc.perform(get("/api/dashboard/overview").session(adminSession))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/leads").session(adminSession))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/leads/import")
                            .session(adminSession)
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    [{"firstName":"Imported","lastName":"Lead","email":"imported@example.com","companyName":"Workflow Test Company","phone":"+201000000000","source":"CSV"}]
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].firstName").value("Imported"));

            mockMvc.perform(get("/api/users").session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].email").value(adminEmail))
                    .andExpect(jsonPath("$[0].roleTitles[0]").value("Administrator"));

            String roleRequest = """
                    {
                        "roleKey": "MARKETING_COORDINATOR",
                        "title": "Marketing Coordinator",
                        "description": "Can review leads but cannot create them.",
                        "permissionKeys": ["dashboard.read", "leads.read"]
                    }
                    """;
            mockMvc.perform(post("/api/tenant/roles")
                            .session(adminSession)
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(roleRequest))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.roleKey").value("MARKETING_COORDINATOR"))
                    .andExpect(jsonPath("$.permissionKeys.length()").value(2));

            String employeeRequest = """
                    {
                        "firstName": "Mariam",
                        "lastName": "Sales",
                        "email": "%s",
                        "password": "EmployeePass123!",
                        "roleKey": "MARKETING_COORDINATOR"
                    }
                    """.formatted(employeeEmail);
            mockMvc.perform(post("/api/users/register")
                            .session(adminSession)
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(employeeRequest))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").value(employeeEmail));

            mockMvc.perform(get("/api/users").session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].email").value(employeeEmail))
                    .andExpect(jsonPath("$[0].roleTitles[0]").value("Marketing Coordinator"));

            String employeeLogin = """
                    {"tenantSlug":"%s","email":"%s","password":"EmployeePass123!"}
                    """.formatted(slug, employeeEmail);
            MvcResult employeeLoginResult = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(employeeLogin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.roleTitles[0]").value("Marketing Coordinator"))
                    .andExpect(jsonPath("$.permissions").value(
                            org.hamcrest.Matchers.hasItem("leads.read")))
                    .andReturn();
            MockHttpSession employeeSession = (MockHttpSession)
                    employeeLoginResult.getRequest().getSession(false);
            assertNotNull(employeeSession);

            mockMvc.perform(get("/api/leads").session(employeeSession))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/leads")
                            .session(employeeSession)
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {"firstName":"Alaa","lastName":"Lead","companyName":"Example","email":null,"phone":null,"source":null}
                                    """))
                    .andExpect(status().isForbidden());
        } finally {
            if (tenant != null) {
                employee = userRepository.findByTenantIdAndEmail(tenant.getId(), employeeEmail).orElse(null);
                admin = userRepository.findByTenantIdAndEmail(tenant.getId(), adminEmail).orElse(null);
                if (employee != null) userRepository.deleteById(employee.getId());
                if (admin != null) userRepository.deleteById(admin.getId());
                leadRepository.deleteAllByTenant_Id(tenant.getId());
                tenantSettingsRepository.deleteById(tenant.getId());
                tenantRepository.deleteById(tenant.getId());
            }
        }
    }
}
