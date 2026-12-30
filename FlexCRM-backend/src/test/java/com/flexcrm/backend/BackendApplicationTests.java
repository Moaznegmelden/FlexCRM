package com.flexcrm.backend;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.tenant.service.TenantService;
import com.flexcrm.backend.tenant.settings.TenantSettingsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flexcrm.backend.user.dto.LoginRequest;
import jakarta.validation.Validation;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BackendApplicationTests {

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private TenantSettingsService tenantSettingsService;

	@InjectMocks
	private TenantService tenantService;

	@Test
	void createTenantShouldFailWhenSettingsCreationFails() {
		when(tenantRepository.findBySlug("rollback-test"))
				.thenReturn(java.util.Optional.empty());

		when(tenantRepository.save(any(Tenant.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		when(tenantSettingsService.createDefaultSettings(any(Tenant.class)))
				.thenThrow(new RuntimeException("Simulated settings failure"));

		assertThrows(
				RuntimeException.class,
				() -> tenantService.createTenant(
						"Rollback Test Company",
						"rollback-test"
				)
		);

		verify(tenantRepository).save(any(Tenant.class));
		verify(tenantSettingsService).createDefaultSettings(any(Tenant.class));
	}

	@Test
	void shouldValidateLoginRequestFields() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();

			var invalidRequest = new LoginRequest(
					"",
					"not-an-email",
					""
			);

			var violations = validator.validate(invalidRequest);

            org.junit.jupiter.api.Assertions.assertEquals(2, violations.size());

			var validRequest = new LoginRequest(
					"acme",
					"ahmed@example.com",
					"StrongPass123!"
			);

			org.junit.jupiter.api.Assertions.assertTrue(
					validator.validate(validRequest).isEmpty()
			);

            var platformLogin = new LoginRequest(
                    "",
                    "platform@example.com",
                    "StrongPlatformPass123!"
            );
            org.junit.jupiter.api.Assertions.assertTrue(
                    validator.validate(platformLogin).isEmpty()
            );
		}
	}
}

