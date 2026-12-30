package com.flexcrm.backend;

import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import com.flexcrm.backend.tenant.service.TenantService;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import com.flexcrm.backend.user.UserService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;


import java.util.UUID;
import jakarta.servlet.http.Cookie;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;



@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSessionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private TenantSettingsRepository tenantSettingsRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldLoginAndReuseSessionForProtectedEndpoint() throws Exception {
        String loginTenantSlug = "session-login-" + UUID.randomUUID();
        String email = "session-" + UUID.randomUUID() + "@example.com";
        String protectedTenantSlug = "session-protected-" + UUID.randomUUID();

        Tenant loginTenant = null;
        User user = null;

        try {
            loginTenant = tenantService.createTenant(
                    "Session Login Test",
                    loginTenantSlug
            );
            loginTenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(loginTenant);

            user = userService.registerUser(
                    loginTenant.getId(),
                    "Session",
                    "Test",
                    email,
                    "StrongPass123!"
            );

            String loginRequest = """
                {
                    "tenantSlug": "%s",
                    "email": "%s",
                    "password": "StrongPass123!"
                }
                """.formatted(loginTenantSlug, email);

            MvcResult loginResult = mockMvc.perform(
                            post("/api/auth/login")
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(loginRequest)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantSlug").value(loginTenantSlug))
                    .andExpect(jsonPath("$.email").value(email))
                    .andReturn();

            MockHttpSession session = (MockHttpSession)
                    loginResult.getRequest().getSession(false);

            Assertions.assertNotNull(
                    session,
                    "Successful login should create an HTTP session."
            );

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantSlug").value(loginTenantSlug))
                    .andExpect(jsonPath("$.email").value(email));

            String createTenantRequest = """
                {
                    "name": "Authenticated Session Test",
                    "slug": "%s"
                }
                """.formatted(protectedTenantSlug);

            mockMvc.perform(
                            post("/api/tenants")
                                    .session(session)
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(createTenantRequest)
                    )
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantSlug").value(loginTenantSlug));

        } finally {
            tenantRepository.findBySlug(protectedTenantSlug)
                    .ifPresent(createdTenant -> {
                        tenantSettingsRepository.deleteById(createdTenant.getId());
                        tenantRepository.deleteById(createdTenant.getId());
                    });

            if (user != null) {
                userRepository.deleteById(user.getId());
            }

            if (loginTenant != null) {
                tenantSettingsRepository.deleteById(loginTenant.getId());
                tenantRepository.deleteById(loginTenant.getId());
            }
        }
    }

    @Test
    void shouldRejectLoginForUnknownTenant() throws Exception {
        String requestBody = """
            {
                "tenantSlug": "missing-tenant-%s",
                "email": "unknown@example.com",
                "password": "WrongPass123!"
            }
            """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid tenant or credentials."))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken() throws Exception {
        String requestBody = """
            {
                "tenantSlug": "any-tenant",
                "email": "unknown@example.com",
                "password": "WrongPass123!"
            }
            """;

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLogoutAndInvalidateSession() throws Exception {
        String tenantSlug = "session-logout-" + UUID.randomUUID();
        String email = "logout-" + UUID.randomUUID() + "@example.com";

        Tenant tenant = null;
        User user = null;

        try {
            tenant = tenantService.createTenant("Session Logout Test", tenantSlug);
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            user = userService.registerUser(
                    tenant.getId(),
                    "Logout",
                    "Test",
                    email,
                    "StrongPass123!"
            );

            String loginRequest = """
                {
                    "tenantSlug": "%s",
                    "email": "%s",
                    "password": "StrongPass123!"
                }
                """.formatted(tenantSlug, email);

            MvcResult loginResult = mockMvc.perform(
                            post("/api/auth/login")
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(loginRequest)
                    )
                    .andExpect(status().isOk())
                    .andReturn();

            MockHttpSession session = (MockHttpSession)
                    loginResult.getRequest().getSession(false);

            Assertions.assertNotNull(session);

            mockMvc.perform(
                            post("/api/auth/logout")
                                    .session(session)
                                    .with(csrf())
                    )
                    .andExpect(status().isNoContent());

            Assertions.assertTrue(
                    session.isInvalid(),
                    "Logout should invalidate the HTTP session."
            );
        } finally {
            if (user != null) {
                userRepository.deleteById(user.getId());
            }

            if (tenant != null) {
                tenantSettingsRepository.deleteById(tenant.getId());
                tenantRepository.deleteById(tenant.getId());
            }
        }
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectCurrentUserWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }



}
