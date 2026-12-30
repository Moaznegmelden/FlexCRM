package com.flexcrm.backend.user.dto;

import com.flexcrm.backend.user.User;

import java.time.LocalDateTime;
import java.util.UUID;

public record RegisterUserResponse(
        UUID id,
        UUID tenantId,
        String firstName,
        String lastName,
        String email,
        String status,
        LocalDateTime createdAt
) {

    public static RegisterUserResponse from(User user) {
        return new RegisterUserResponse(
                user.getId(),
                user.getTenant().getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
