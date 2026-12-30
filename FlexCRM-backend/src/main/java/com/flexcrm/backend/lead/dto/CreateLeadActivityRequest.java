package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadActivityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateLeadActivityRequest(
        @NotNull(message = "Choose an action type.")
        LeadActivityType activityType,

        @Size(max = 30, message = "Action result must not exceed 30 characters.")
        String result,

        @NotBlank(message = "Add feedback about this action.")
        @Size(max = 2000, message = "Feedback must not exceed 2000 characters.")
        String feedback
) { }
