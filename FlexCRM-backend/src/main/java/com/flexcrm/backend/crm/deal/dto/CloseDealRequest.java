package com.flexcrm.backend.crm.deal.dto;

import com.flexcrm.backend.crm.deal.DealStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CloseDealRequest(
        @NotNull DealStatus status,
        boolean returnToLeads,
        @Size(max = 1000) String reason
) { }
