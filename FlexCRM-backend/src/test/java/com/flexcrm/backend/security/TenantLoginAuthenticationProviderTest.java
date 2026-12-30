package com.flexcrm.backend.security;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.Role;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserAuthenticationService;
import com.flexcrm.backend.user.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantLoginAuthenticationProviderTest {

    @Test
    void shouldReturnAuthenticatedPrincipalWithRole() {
        UserAuthenticationService userAuthenticationService =
                mock(UserAuthenticationService.class);
        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);
        Role role = mock(Role.class);

        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        when(userAuthenticationService.authenticate(
                "acme",
                "ahmed@example.com",
                "StrongPass123!"
        )).thenReturn(user);

        when(user.getId()).thenReturn(userId);
        when(user.getTenant()).thenReturn(tenant);
        when(user.getEmail()).thenReturn("ahmed@example.com");
        when(user.getRoles()).thenReturn(Set.of(role));

        when(tenant.getId()).thenReturn(tenantId);
        when(tenant.getSlug()).thenReturn("acme");
        when(role.getName()).thenReturn("SALES_REP");

        TenantLoginAuthenticationToken loginToken =
                new TenantLoginAuthenticationToken(
                        new LoginRequest(
                                "acme",
                                "ahmed@example.com",
                                "StrongPass123!"
                        )
                );

        TenantLoginAuthenticationProvider provider =
                new TenantLoginAuthenticationProvider(
                        userAuthenticationService
                );

        Authentication result = provider.authenticate(loginToken);

        assertTrue(result.isAuthenticated());

        FlexCrmPrincipal principal = assertInstanceOf(
                FlexCrmPrincipal.class,
                result.getPrincipal()
        );

        assertEquals(userId, principal.userId());
        assertEquals(tenantId, principal.tenantId());
        assertEquals("ROLE_SALES_REP",
                result.getAuthorities().iterator().next().getAuthority());
        assertNull(result.getCredentials());
        assertNull(loginToken.getCredentials());
    }
}