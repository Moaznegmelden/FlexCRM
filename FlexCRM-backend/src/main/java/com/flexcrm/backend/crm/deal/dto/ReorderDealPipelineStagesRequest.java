package com.flexcrm.backend.crm.deal.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ReorderDealPipelineStagesRequest(@NotNull @Size(min = 1) List<@NotNull UUID> stageIds) { }
