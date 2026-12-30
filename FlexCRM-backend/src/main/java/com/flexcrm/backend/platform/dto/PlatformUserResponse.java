package com.flexcrm.backend.platform.dto;

import com.flexcrm.backend.platform.PlatformUser;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PlatformUserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String status,
        boolean owner,
        List<String> permissions,
        LocalDateTime createdAt
) {

    public static PlatformUserResponse from(PlatformUser user) {
        return new PlatformUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getStatus(),
                user.isOwner(),
                user.getPermissions().stream().sorted().toList(),
                user.getCreatedAt()
        );
    }
}
