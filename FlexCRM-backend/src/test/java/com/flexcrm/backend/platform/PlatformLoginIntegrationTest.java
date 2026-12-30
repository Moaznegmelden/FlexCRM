package com.flexcrm.backend.platform;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlatformLoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlatformUserRepository platformUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldLoginPlatformOwnerWithoutWorkspaceAndReuseSession() throws Exception {
        String email = "platform-" + UUID.randomUUID() + "@example.com";
        String rawPassword = "StrongPlatformPass123!";
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        PlatformUser owner = new PlatformUser();
        owner.setId(userId);
        owner.setFirstName("Platform");
        owner.setLastName("Owner");
        owner.setEmail(email);
        owner.setPasswordHash(passwordEncoder.encode(rawPassword));
        owner.setStatus("ACTIVE");
        owner.setOwner(true);
        owner.setPermissions(java.util.Set.of(
                "platform.companies.manage",
                "platform.modules.manage",
                "platform.users.manage",
                "platform.tenant-users.manage"
        ));
        owner.setCreatedAt(now);
        owner.setUpdatedAt(now);
        platformUserRepository.save(owner);

        try {
            String requestBody = """
                    {
                        "tenantSlug": "",
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, rawPassword);

            var loginResult = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accountType").value("PLATFORM"))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.tenantId").doesNotExist())
                    .andReturn();

            MockHttpSession session =
                    (MockHttpSession) loginResult.getRequest().getSession(false);
            assertNotNull(session);

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accountType").value("PLATFORM"))
                    .andExpect(jsonPath("$.permissions").isArray());
        } finally {
            platformUserRepository.deleteById(userId);
        }
    }
}
