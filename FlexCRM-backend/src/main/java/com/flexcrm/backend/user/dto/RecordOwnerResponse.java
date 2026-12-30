package com.flexcrm.backend.user.dto;

import com.flexcrm.backend.user.User;

import java.util.UUID;

public record RecordOwnerResponse(UUID id, String name, String email) {
    public static RecordOwnerResponse from(User user) {
        if (user == null) return null;
        String name = (user.getFirstName() + " " + user.getLastName()).trim();
        return new RecordOwnerResponse(user.getId(), name.isBlank() ? user.getEmail() : name, user.getEmail());
    }
}
