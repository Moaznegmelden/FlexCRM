package com.flexcrm.backend.crm.deal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDealPipelineStageRequest(@NotBlank @Size(max = 100) String label,
                                             @Min(0) @Max(100) int probability) { }
