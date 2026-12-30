package com.flexcrm.backend.security;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.Role;
import com.flexcrm.backend.user.User;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FlexCrmPrincipalTest {

    @Test
    void shouldCreatePrincipalWithTenantAndRoles() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        User user = mock(User.class);
        Tenant tenant = mock(Tenant.class);
        Role role = mock(Role.class);

        when(user.getId()).thenReturn(userId);
        when(user.getTenant()).thenReturn(tenant);
        when(user.getEmail()).thenReturn("ahmed@example.com");
        when(user.getRoles()).thenReturn(Set.of(role));

        when(tenant.getId()).thenReturn(tenantId);
        when(tenant.getSlug()).thenReturn("acme");

        when(role.getName()).thenReturn("SALES_REP");

        FlexCrmPrincipal principal = FlexCrmPrincipal.from(user);

        assertEquals(userId, principal.userId());
        assertEquals(tenantId, principal.tenantId());
        assertEquals("acme", principal.tenantSlug());
        assertEquals("ahmed@example.com", principal.email());
        assertEquals(List.of("ROLE_SALES_REP"), principal.roles());
    }
}