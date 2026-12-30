package com.flexcrm.backend;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.service.TenantService;
import com.flexcrm.backend.tenant.settings.TenantSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.ActiveProfiles;
import com.flexcrm.backend.tenant.entity.TenantSettings;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import com.flexcrm.backend.exception.DuplicateTenantSlugException;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.security.PlatformPrincipal;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;

import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserService;
import com.flexcrm.backend.user.UserRepository;
import com.flexcrm.backend.user.RoleRepository;
import com.flexcrm.backend.tenant.TenantStatus;
import org.springframework.security.crypto.password.PasswordEncoder;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import org.springframework.security.test.context.support.WithMockUser;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.util.UUID;

import org.junit.jupiter.api.Assertions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantTransactionIntegrationTest {


    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private TenantSettingsRepository tenantSettingsRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockitoSpyBean
    private TenantSettingsService tenantSettingsService;

    @Test
    void shouldRollbackTenantWhenSettingsCreationFails() {

        String slug = "rollback-integration-test";

        doThrow(new RuntimeException("Simulated settings failure"))
                .when(tenantSettingsService)
                .createDefaultSettings(any(Tenant.class));

        assertThrows(
                RuntimeException.class,
                () -> tenantService.createTenant(
                        "Rollback Integration Test",
                        slug
                )
        );

        assertFalse(
                tenantRepository.findBySlug(slug).isPresent(),
                "Tenant should not exist after transaction rollback"
        );
    }

    @Test
    void shouldCreateTenantWithDefaultSettings() {
        String slug = "settings-success-test";
        java.util.UUID tenantId = null;

        try {
            // Create a new tenant
            Tenant tenant = tenantService.createTenant(
                    "Settings Success Test",
                    slug
            );

            tenantId = tenant.getId();

            // Verify that the tenant was saved
            assertFalse(
                    tenantRepository.findBySlug(slug).isEmpty(),
                    "Tenant should exist after successful creation"
            );

            // Retrieve the tenant settings
            TenantSettings settings = tenantSettingsRepository
                    .findById(tenantId)
                    .orElseThrow(() ->
                            new AssertionError("Tenant settings should exist")
                    );

            // Verify the default settings
            org.junit.jupiter.api.Assertions.assertEquals(
                    "en",
                    settings.getDefaultLanguage()
            );

            org.junit.jupiter.api.Assertions.assertEquals(
                    "USD",
                    settings.getDefaultCurrency()
            );

            org.junit.jupiter.api.Assertions.assertEquals(
                    "UTC",
                    settings.getDefaultTimezone()
            );

            org.junit.jupiter.api.Assertions.assertEquals(
                    tenantId,
                    settings.getTenantId(),
                    "Settings should belong to the created tenant"
            );

        } finally {
            // Clean up test data: settings first, then tenant
            if (tenantId != null) {
                tenantSettingsRepository.deleteById(tenantId);
                tenantRepository.deleteById(tenantId);
            }
        }
    }

    @Test
    void shouldRejectDuplicateTenantSlug() {
        String slug = "duplicate-slug-test";

        Tenant firstTenant = tenantService.createTenant(
                "First Duplicate Test Company",
                slug
        );

        try {
            assertThrows(
                    DuplicateTenantSlugException.class,
                    () -> tenantService.createTenant(
                            "Second Duplicate Test Company",
                            slug
                    )
            );
        } finally {
            tenantSettingsRepository.deleteById(firstTenant.getId());
            tenantRepository.deleteById(firstTenant.getId());
        }
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(authorities = "platform.companies.manage")
    void shouldCreateTenantThroughHttp() throws Exception {
        String requestBody = """
                {
                "name": "HTTP Integration Test Company",
                "slug": "http-integration-test"
                }
                """;


        try {
            mockMvc.perform(
                            post("/api/tenants")
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(requestBody)
                    )
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("HTTP Integration Test Company"))
                    .andExpect(jsonPath("$.slug").value("http-integration-test"));
        } finally {
            tenantRepository.findBySlug("http-integration-test")
                    .ifPresent(tenant -> {
                        tenantSettingsRepository.deleteById(tenant.getId());
                        tenantRepository.deleteById(tenant.getId());
                    });
        }


    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(authorities = "platform.companies.manage")
    void shouldReturnConflictWhenTenantSlugAlreadyExistsThroughHttp() throws Exception {
        String slug = "http-duplicate-slug-test";


        Tenant firstTenant = tenantService.createTenant(
                "First HTTP Company",
                slug
        );

        String requestBody = """
                {
                    "name": "Second HTTP Company",
                    "slug": "http-duplicate-slug-test"
                }
                """;

        try {
            mockMvc.perform(
                            post("/api/tenants")
                                    .with(csrf())
                                    .contentType(APPLICATION_JSON)
                                    .content(requestBody)
                    )
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.error").value("DUPLICATE_TENANT_SLUG"))
                    .andExpect(jsonPath("$.message").value("This company slug is already in use."))
                    .andExpect(jsonPath("$.details").isEmpty());
        } finally {
            tenantSettingsRepository.deleteById(firstTenant.getId());
            tenantRepository.deleteById(firstTenant.getId());
        }


    }

    @Test
    void shouldRejectDuplicateSlugAtDatabaseLevel() {
        String slug = "database-unique-constraint-test";

        Tenant firstTenant = tenantService.createTenant(
                "First Database Constraint Company",
                slug
        );

        try {
            assertThrows(
                    DataIntegrityViolationException.class,
                    () -> transactionTemplate.executeWithoutResult(status -> {
                        Tenant duplicateTenant = new Tenant();

                        duplicateTenant.setId(java.util.UUID.randomUUID());
                        duplicateTenant.setName("Duplicate Database Constraint Company");
                        duplicateTenant.setSlug(slug);
                        duplicateTenant.setStatus(
                                com.flexcrm.backend.tenant.TenantStatus.PENDING
                        );

                        java.time.LocalDateTime now =
                                java.time.LocalDateTime.now(java.time.Clock.systemUTC());

                        duplicateTenant.setCreatedAt(now);
                        duplicateTenant.setUpdatedAt(now);

                        tenantRepository.saveAndFlush(duplicateTenant);
                    })
            );
        } finally {
            tenantSettingsRepository.deleteById(firstTenant.getId());
            tenantRepository.deleteById(firstTenant.getId());
        }
    }

    @Test
    void shouldReturnDatabaseErrorForUnrelatedIntegrityViolation() {

        com.flexcrm.backend.exception.GlobalExceptionHandler handler =
                new com.flexcrm.backend.exception.GlobalExceptionHandler();

        org.springframework.dao.DataIntegrityViolationException exception =
                new org.springframework.dao.DataIntegrityViolationException(
                        "Simulated database constraint violation",
                        new RuntimeException("Some other constraint failed")
                );

        org.springframework.http.ResponseEntity<
                com.flexcrm.backend.exception.ApiErrorResponse
                > response = handler.handleDataIntegrityViolation(exception);

        org.junit.jupiter.api.Assertions.assertEquals(
                500,
                response.getStatusCode().value()
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                "DATABASE_ERROR",
                response.getBody().getError()
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                "An unexpected database constraint error occurred.",
                response.getBody().getMessage()
        );

        org.junit.jupiter.api.Assertions.assertTrue(
                response.getBody().getDetails().isEmpty()
        );
    }


    @Test
    void shouldRegisterUserWithHashedPasswordAndDefaultRole() {
        String slug = "user-registration-test";
        String email = "ahmed.registration@example.com";
        java.util.UUID tenantId = null;
        java.util.UUID userId = null;

        try {
            // Create tenant
            Tenant tenant = tenantService.createTenant(
                    "User Registration Test",
                    slug
            );

            tenantId = tenant.getId();

            // Activate tenant
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            // Register user
            User user = userService.registerUser(
                    tenantId,
                    "Ahmed",
                    "Mohamed",
                    email,
                    "StrongPass123!"
            );

            userId = user.getId();

            // Verify user was saved
            User savedUser = userRepository.findById(userId)
                    .orElseThrow(() ->
                            new AssertionError("User should have been saved")
                    );

            // Verify tenant relationship
            org.junit.jupiter.api.Assertions.assertEquals(
                    tenantId,
                    savedUser.getTenant().getId()
            );

            // Verify password hashing
            org.junit.jupiter.api.Assertions.assertNotEquals(
                    "StrongPass123!",
                    savedUser.getPasswordHash()
            );

            org.junit.jupiter.api.Assertions.assertTrue(
                    passwordEncoder.matches(
                            "StrongPass123!",
                            savedUser.getPasswordHash()
                    )
            );

            // Verify default role
            User savedUserWithRoles = userRepository.findWithRolesById(userId)
                    .orElseThrow(() ->
                            new AssertionError("User should have been saved")
                    );

            org.junit.jupiter.api.Assertions.assertTrue(
                    savedUserWithRoles.getRoles().stream()
                            .anyMatch(role ->
                                    "SALES_REP".equals(role.getName())
                            ),
                    "New user should have the SALES_REP role"
            );

        } finally {
            if (userId != null) {
                userRepository.deleteById(userId);
            }

            if (tenantId != null) {
                tenantSettingsRepository.deleteById(tenantId);
                tenantRepository.deleteById(tenantId);
            }
        }
    }


    @Test
    void shouldFindUserByTenantSlugAndEmail() {
        String slug = "login-lookup-" + UUID.randomUUID();
        String email = "ahmed.login.lookup@example.com";

        Tenant tenant = tenantService.createTenant(
                "Login Lookup Test",
                slug
        );

        User registeredUser = null;

        try {
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            registeredUser = userService.registerUser(
                    tenant.getId(),
                    "Ahmed",
                    "Mohamed",
                    email,
                    "StrongPass123!"
            );

            User foundUser = userRepository
                    .findByTenant_SlugAndEmail(slug, email)
                    .orElseThrow(() -> new AssertionError("User should be found"));

            Assertions.assertEquals(registeredUser.getId(), foundUser.getId());
            Assertions.assertEquals(tenant.getId(), foundUser.getTenant().getId());
            Assertions.assertTrue(
                    foundUser.getRoles().stream()
                            .anyMatch(role -> "SALES_REP".equals(role.getName()))
            );
        } finally {
            if (registeredUser != null) {
                userRepository.deleteById(registeredUser.getId());
            }

            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }

    @Test
    void shouldRejectRegistrationWhenTenantDoesNotExist() {
        UUID nonexistentTenantId = UUID.randomUUID();

        IllegalArgumentException exception = Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> userService.registerUser(
                        nonexistentTenantId,
                        "Ahmed",
                        "Mohamed",
                        "ahmed.missing.tenant@example.com",
                        "StrongPass123!"
                )
        );

        Assertions.assertEquals(
                "Tenant not found.",
                exception.getMessage()
        );
    }


    @Test
    void shouldRejectRegistrationWhenTenantIsNotActive() {
        String slug = "pending-user-registration-" + UUID.randomUUID();

        Tenant tenant = tenantService.createTenant(
                "Pending User Registration Test",
                slug
        );

        try {
            IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> userService.registerUser(
                            tenant.getId(),
                            "Ahmed",
                            "Mohamed",
                            "ahmed.pending@example.com",
                            "StrongPass123!"
                    )
            );

            Assertions.assertEquals(
                    "Registration is not allowed for this tenant.",
                    exception.getMessage()
            );
        } finally {
            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }


    @Test
    void shouldRejectDuplicateEmailWithinSameTenant() {
        String slug = "duplicate-email-" + UUID.randomUUID();

        Tenant tenant = tenantService.createTenant(
                "Duplicate Email Test",
                slug
        );

        User registeredUser = null;

        try {
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            registeredUser = userService.registerUser(
                    tenant.getId(),
                    "Ahmed",
                    "Mohamed",
                    "ahmed.duplicate@example.com",
                    "StrongPass123!"
            );

            IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> userService.registerUser(
                            tenant.getId(),
                            "Mohamed",
                            "Ali",
                            "ahmed.duplicate@example.com",
                            "StrongPass123!"
                    )
            );

            Assertions.assertEquals(
                    "This email is already registered for this tenant.",
                    exception.getMessage()
            );
        } finally {
            if (registeredUser != null) {
                userRepository.deleteById(registeredUser.getId());
            }

            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }


    @Test
    void shouldRejectPasswordShorterThanEightCharacters() {
        String slug = "weak-password-" + UUID.randomUUID();

        Tenant tenant = tenantService.createTenant(
                "Weak Password Test",
                slug
        );

        try {
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> userService.registerUser(
                            tenant.getId(),
                            "Ahmed",
                            "Mohamed",
                            "ahmed.weak.password@example.com",
                            "1234567"
                    )
            );

            Assertions.assertEquals(
                    "Password must contain at least 8 characters.",
                    exception.getMessage()
            );
        } finally {
            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }

    @Test
    void shouldAllowSameEmailInDifferentTenants() {
        Tenant tenantA = null;
        Tenant tenantB = null;
        User userA = null;
        User userB = null;

        try {
            tenantA = tenantService.createTenant(
                    "Same Email Tenant A",
                    "same-email-a-" + UUID.randomUUID()
            );
            tenantA.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenantA);

            tenantB = tenantService.createTenant(
                    "Same Email Tenant B",
                    "same-email-b-" + UUID.randomUUID()
            );
            tenantB.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenantB);

            String email = "ahmed.multitenant@example.com";

            userA = userService.registerUser(
                    tenantA.getId(),
                    "Ahmed",
                    "Mohamed",
                    email,
                    "StrongPass123!"
            );

            userB = userService.registerUser(
                    tenantB.getId(),
                    "Ahmed",
                    "Mohamed",
                    email,
                    "StrongPass123!"
            );

            Assertions.assertNotEquals(userA.getId(), userB.getId());
            Assertions.assertEquals(tenantA.getId(), userA.getTenant().getId());
            Assertions.assertEquals(tenantB.getId(), userB.getTenant().getId());
        } finally {
            if (userA != null) {
                userRepository.deleteById(userA.getId());
            }

            if (userB != null) {
                userRepository.deleteById(userB.getId());
            }

            if (tenantA != null) {
                tenantSettingsRepository.deleteById(tenantA.getId());
                tenantRepository.deleteById(tenantA.getId());
            }

            if (tenantB != null) {
                tenantSettingsRepository.deleteById(tenantB.getId());
                tenantRepository.deleteById(tenantB.getId());
            }
        }
    }


    @Test
    void shouldRegisterUserThroughApi() throws Exception {
        String slug = "registration-api-" + UUID.randomUUID();
        String email = "ahmed.api.test@example.com";

        Tenant tenant = tenantService.createTenant(
                "Registration API Test",
                slug
        );

        try {
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);

            String requestBody = """
                {
                    "firstName": "Ahmed",
                    "lastName": "Mohamed",
                    "email": "%s",
                    "password": "StrongPass123!",
                    "roleKey": "SALES_REP"
                }
                """.formatted(email);

            mockMvc.perform(post("/api/users/register")
                            .with(tenantAdmin(tenant.getId(), slug))
                            .with(csrf())
                            .contentType(APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.tenantId").value(tenant.getId().toString()))
                    .andExpect(jsonPath("$.firstName").value("Ahmed"))
                    .andExpect(jsonPath("$.lastName").value("Mohamed"))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.password").doesNotExist());
        } finally {
            userRepository.findByTenantIdAndEmail(tenant.getId(), email)
                    .ifPresent(user -> userRepository.deleteById(user.getId()));

            tenantSettingsRepository.deleteById(tenant.getId());
            tenantRepository.deleteById(tenant.getId());
        }
    }


    @Test
    void shouldRejectInvalidRegistrationRequest() throws Exception {
        String requestBody = """
            {
                "firstName": "Ahmed",
                "lastName": "Mohamed",
                "email": "ahmed.invalid@example.com",
                "password": "1234567",
                "roleKey": "SALES_REP"
            }
            """;

        mockMvc.perform(post("/api/users/register")
                        .with(tenantAdmin(UUID.randomUUID(), "validation-test"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.details[0]")
                        .value("Password must be between 8 and 72 characters."));
    }



    @Test
    void shouldReturnStandardErrorWhenRegistrationTenantDoesNotExist() throws Exception {
        String requestBody = """
            {
                "firstName": "Ahmed",
                "lastName": "Mohamed",
                "email": "ahmed.missing.tenant@example.com",
                "password": "StrongPass123!",
                "roleKey": "SALES_REP"
            }
            """;

        mockMvc.perform(post("/api/users/register")
                        .with(tenantAdmin(UUID.randomUUID(), "missing-tenant"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Tenant not found."))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    private static RequestPostProcessor tenantAdmin(UUID tenantId, String tenantSlug) {
        FlexCrmPrincipal principal = new FlexCrmPrincipal(
                "TENANT",
                UUID.randomUUID(),
                tenantId,
                tenantSlug,
                "Test Company",
                "Test",
                "Admin",
                "admin@example.com",
                java.util.List.of("ROLE_ADMIN"),
                java.util.List.of("Administrator"),
                java.util.List.of("organization.users.manage")
        );
        var authenticatedUser = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                java.util.List.of(new SimpleGrantedAuthority("organization.users.manage"))
        );
        return authentication(authenticatedUser);
    }

    @Test
    void shouldRejectPlatformOwnerFromRegisteringWorkspaceUser() throws Exception {
        PlatformPrincipal principal = new PlatformPrincipal(
                "PLATFORM",
                UUID.randomUUID(),
                "Platform",
                "Owner",
                "owner@example.com",
                true,
                java.util.List.of(
                        "platform.companies.manage",
                        "platform.modules.manage",
                        "platform.users.manage"
                )
        );
        var authenticatedOwner = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.permissions().stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList()
        );
        String requestBody = """
                {
                    "firstName": "Employee",
                    "lastName": "Test",
                    "email": "employee@example.com",
                    "password": "StrongPass123!",
                    "roleKey": "SALES_REP"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .with(authentication(authenticatedOwner))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isForbidden());
    }






    @Test
    void shouldExposeHealthEndpointWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("FlexCRM"))
                .andExpect(jsonPath("$.status").value("UP"));
    }


    @Test
    void shouldRejectTenantCreationWithoutAuthentication() throws Exception {
        String requestBody = """
                {
                    "name": "Unauthenticated Test Company",
                    "slug": "unauthenticated-test-company"
                }
                """;

        mockMvc.perform(post("/api/tenants")
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }


}

