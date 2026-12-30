package com.flexcrm.backend.crm.task.dto;

import com.flexcrm.backend.user.User;

import java.util.UUID;

public record CrmTaskAssigneeResponse(UUID id, String firstName, String lastName, String email) {
    public static CrmTaskAssigneeResponse from(User user) {
        return new CrmTaskAssigneeResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail());
    }
}
