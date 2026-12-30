package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadType;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StartLeadWorkCycleRequest(
        LeadType leadType,
        UUID campaignId,
        @Size(max = 160, message = "Campaign name must not exceed 160 characters.")
        String campaignName
) { }
