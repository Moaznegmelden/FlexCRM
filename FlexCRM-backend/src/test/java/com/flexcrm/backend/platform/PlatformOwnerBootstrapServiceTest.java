package com.flexcrm.backend.platform;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformOwnerBootstrapServiceTest {

    @Test
    void shouldCreateOnlyTheFirstPlatformOwnerAndStoreEncodedPassword() {
        PlatformUserRepository repository = mock(PlatformUserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByOwnerTrue()).thenReturn(false);
        when(passwordEncoder.encode("StrongPlatformPass123!")).thenReturn("encoded-hash");
        when(repository.save(any(PlatformUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlatformOwnerBootstrapService service =
                new PlatformOwnerBootstrapService(repository, passwordEncoder);

        boolean created = service.createFirstOwnerIfNeeded(
                true,
                " Moaz ",
                " Ahmed ",
                " MOAZ@EXAMPLE.COM ",
                "StrongPlatformPass123!"
        );

        assertTrue(created);
        var captor = org.mockito.ArgumentCaptor.forClass(PlatformUser.class);
        verify(repository).save(captor.capture());
        PlatformUser owner = captor.getValue();
        assertEquals("Moaz", owner.getFirstName());
        assertEquals("Ahmed", owner.getLastName());
        assertEquals("moaz@example.com", owner.getEmail());
        assertTrue(owner.isOwner());
        assertTrue(owner.getPermissions().contains("platform.users.manage"));
        assertNotEquals("StrongPlatformPass123!", owner.getPasswordHash());
        assertEquals("encoded-hash", owner.getPasswordHash());
    }

    @Test
    void shouldNotCreateAnotherPlatformOwnerAfterBootstrap() {
        PlatformUserRepository repository = mock(PlatformUserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByOwnerTrue()).thenReturn(true);

        PlatformOwnerBootstrapService service =
                new PlatformOwnerBootstrapService(repository, passwordEncoder);

        boolean created = service.createFirstOwnerIfNeeded(
                true,
                "Moaz",
                "Ahmed",
                "moaz@example.com",
                "StrongPlatformPass123!"
        );

        assertFalse(created);
        verify(repository, never()).save(any(PlatformUser.class));
        verify(passwordEncoder, never()).encode(any());
    }
}
