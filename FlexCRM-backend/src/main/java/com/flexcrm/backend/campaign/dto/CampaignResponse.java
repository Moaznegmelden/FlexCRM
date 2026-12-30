package com.flexcrm.backend.campaign.dto;

import com.flexcrm.backend.campaign.CampaignStatus;
import com.flexcrm.backend.campaign.CrmCampaign;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CampaignResponse(
        UUID id,
        String name,
        String channel,
        String objective,
        CampaignStatus status,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal budget,
        long leadCount,
        LocalDateTime createdAt
) {
    public static CampaignResponse from(CrmCampaign campaign, long leadCount) {
        return new CampaignResponse(campaign.getId(), campaign.getName(), campaign.getChannel(),
                campaign.getObjective(), campaign.getStatus(), campaign.getStartDate(),
                campaign.getEndDate(), campaign.getBudget(), leadCount, campaign.getCreatedAt());
    }
}
