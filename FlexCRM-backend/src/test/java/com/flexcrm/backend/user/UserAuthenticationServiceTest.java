package com.flexcrm.backend.user;

import com.flexcrm.backend.tenant.TenantStatus;
import com.flexcrm.backend.tenant.entity.Tenant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldAuthenticateUserByTenantSlugAndEmail() {
        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);

        when(userRepository.findByTenant_SlugAndEmail(
                "acme",
                "ahmed@example.com"
        )).thenReturn(Optional.of(user));

        when(user.getTenant()).thenReturn(tenant);
        when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);
        when(user.getStatus()).thenReturn("ACTIVE");
        when(user.getPasswordHash()).thenReturn("stored-password-hash");

        when(passwordEncoder.matches(
                "StrongPass123!",
                "stored-password-hash"
        )).thenReturn(true);

        UserAuthenticationService service =
                new UserAuthenticationService(userRepository, passwordEncoder);

        User authenticatedUser = service.authenticate(
                " Acme ",
                "AHMED@example.com",
                "StrongPass123!"
        );

        assertSame(user, authenticatedUser);
        verify(userRepository).findByTenant_SlugAndEmail(
                "acme",
                "ahmed@example.com"
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {
        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);

        when(userRepository.findByTenant_SlugAndEmail(
                "acme",
                "ahmed@example.com"
        )).thenReturn(Optional.of(user));

        when(user.getTenant()).thenReturn(tenant);
        when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);
        when(user.getStatus()).thenReturn("ACTIVE");
        when(user.getPasswordHash()).thenReturn("stored-password-hash");

        when(passwordEncoder.matches(
                "WrongPass123!",
                "stored-password-hash"
        )).thenReturn(false);

        UserAuthenticationService service =
                new UserAuthenticationService(userRepository, passwordEncoder);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.security.authentication.BadCredentialsException.class,
                () -> service.authenticate(
                        "acme",
                        "ahmed@example.com",
                        "WrongPass123!"
                )
        );
    }

    @Test
    void shouldRejectLoginForInactiveTenant() {
        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);

        when(userRepository.findByTenant_SlugAndEmail(
                "acme",
                "ahmed@example.com"
        )).thenReturn(Optional.of(user));

        when(user.getTenant()).thenReturn(tenant);
        when(tenant.getStatus()).thenReturn(TenantStatus.SUSPENDED);
        when(user.getStatus()).thenReturn("ACTIVE");
        when(user.getPasswordHash()).thenReturn("stored-password-hash");

        when(passwordEncoder.matches(
                "StrongPass123!",
                "stored-password-hash"
        )).thenReturn(true);

        UserAuthenticationService service =
                new UserAuthenticationService(userRepository, passwordEncoder);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.security.authentication.BadCredentialsException.class,
                () -> service.authenticate(
                        "acme",
                        "ahmed@example.com",
                        "StrongPass123!"
                )
        );
    }

    @Test
    void shouldRejectLoginForInactiveUser() {
        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);

        when(userRepository.findByTenant_SlugAndEmail(
                "acme",
                "ahmed@example.com"
        )).thenReturn(Optional.of(user));

        when(user.getTenant()).thenReturn(tenant);
        when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);
        when(user.getStatus()).thenReturn("INACTIVE");
        when(user.getPasswordHash()).thenReturn("stored-password-hash");

        when(passwordEncoder.matches(
                "StrongPass123!",
                "stored-password-hash"
        )).thenReturn(true);

        UserAuthenticationService service =
                new UserAuthenticationService(userRepository, passwordEncoder);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.security.authentication.BadCredentialsException.class,
                () -> service.authenticate(
                        "acme",
                        "ahmed@example.com",
                        "StrongPass123!"
                )
        );
    }

    @Test
    void shouldRejectLoginWhenUserDoesNotExist() {
        when(userRepository.findByTenant_SlugAndEmail(
                "acme",
                "missing@example.com"
        )).thenReturn(Optional.empty());

        UserAuthenticationService service =
                new UserAuthenticationService(userRepository, passwordEncoder);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.security.authentication.BadCredentialsException.class,
                () -> service.authenticate(
                        "acme",
                        "missing@example.com",
                        "StrongPass123!"
                )
        );
    }
}