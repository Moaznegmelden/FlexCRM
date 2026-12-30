package com.flexcrm.backend.crm.task.dto;

import com.flexcrm.backend.crm.task.CrmTask;
import com.flexcrm.backend.crm.task.CrmTaskPriority;
import com.flexcrm.backend.crm.task.CrmTaskStatus;
import com.flexcrm.backend.crm.task.CrmTaskTargetType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CrmTaskResponse(
        UUID id,
        String title,
        String description,
        LocalDate dueDate,
        CrmTaskStatus status,
        CrmTaskPriority priority,
        UUID assignedToUserId,
        String assignedToName,
        UUID createdByUserId,
        String createdByName,
        CrmTaskTargetType targetType,
        UUID targetId,
        String targetName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime completedAt
) {
    public static CrmTaskResponse from(CrmTask task) {
        CrmTaskTargetType targetType = null;
        UUID targetId = null;
        String targetName = null;
        if (task.getLead() != null) {
            targetType = CrmTaskTargetType.LEAD;
            targetId = task.getLead().getId();
            targetName = task.getLead().getFirstName() + " " + task.getLead().getLastName();
        } else if (task.getContact() != null) {
            targetType = CrmTaskTargetType.CONTACT;
            targetId = task.getContact().getId();
            targetName = task.getContact().getFirstName() + " " + task.getContact().getLastName();
        } else if (task.getDeal() != null) {
            targetType = CrmTaskTargetType.DEAL;
            targetId = task.getDeal().getId();
            targetName = task.getDeal().getTitle();
        }
        return new CrmTaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getDueDate(),
                task.getStatus(), task.getPriority(), task.getAssignedTo().getId(), fullName(task.getAssignedTo()),
                task.getCreatedBy().getId(), fullName(task.getCreatedBy()), targetType, targetId, targetName,
                task.getCreatedAt(), task.getUpdatedAt(), task.getCompletedAt());
    }

    private static String fullName(com.flexcrm.backend.user.User user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
