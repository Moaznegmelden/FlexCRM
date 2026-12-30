package com.flexcrm.backend.crm.task.dto;

import com.flexcrm.backend.crm.task.CrmTaskPriority;
import com.flexcrm.backend.crm.task.CrmTaskTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record SaveCrmTaskRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull LocalDate dueDate,
        @NotNull CrmTaskPriority priority,
        @NotNull UUID assignedToUserId,
        CrmTaskTargetType targetType,
        UUID targetId
) { }
