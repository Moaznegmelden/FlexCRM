package com.flexcrm.backend.lead.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisqualifyLeadRequest(
        @NotBlank(message = "Add a reason for disqualifying this lead.")
        @Size(max = 1000, message = "The disqualification reason must not exceed 1000 characters.")
        String reason
) { }
