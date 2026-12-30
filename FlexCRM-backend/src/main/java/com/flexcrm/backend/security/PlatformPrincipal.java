package com.flexcrm.backend.security;

import com.flexcrm.backend.platform.PlatformUser;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

public record PlatformPrincipal(
        String accountType,
        UUID userId,
        String firstName,
        String lastName,
        String email,
        boolean owner,
        List<String> permissions
) implements Serializable {

    public static PlatformPrincipal from(PlatformUser user) {
        return new PlatformPrincipal(
                "PLATFORM",
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.isOwner(),
                user.getPermissions().stream().sorted().toList()
        );
    }
}
