package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadCycleOutcome;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CompleteLeadWorkCycleRequest(
        @NotNull(message = "Choose the final lead outcome.")
        LeadCycleOutcome outcome,

        @NotBlank(message = "Add feedback for the final outcome.")
        @Size(max = 2000, message = "Feedback must not exceed 2000 characters.")
        String feedback
) { }
