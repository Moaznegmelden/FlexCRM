package com.flexcrm.backend.crm.task.dto;

import com.flexcrm.backend.crm.task.CrmTaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateCrmTaskStatusRequest(@NotNull CrmTaskStatus status) { }
