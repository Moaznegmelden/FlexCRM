package com.flexcrm.backend.campaign.dto;

import com.flexcrm.backend.campaign.CampaignStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SaveCampaignRequest(
        @NotBlank(message = "Campaign name is required.")
        @Size(max = 160, message = "Campaign name must not exceed 160 characters.")
        String name,

        @Size(max = 80, message = "Channel must not exceed 80 characters.")
        String channel,

        @Size(max = 500, message = "Objective must not exceed 500 characters.")
        String objective,

        CampaignStatus status,
        LocalDate startDate,
        LocalDate endDate,

        @DecimalMin(value = "0.0", inclusive = true, message = "Budget cannot be negative.")
        BigDecimal budget
) { }
