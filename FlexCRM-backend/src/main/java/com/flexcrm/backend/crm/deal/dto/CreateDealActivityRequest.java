package com.flexcrm.backend.crm.deal.dto;

import com.flexcrm.backend.crm.deal.DealActivityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDealActivityRequest(@NotNull DealActivityType activityType,
                                        @Size(max = 40) String result,
                                        @NotBlank @Size(max = 2000) String feedback) { }
