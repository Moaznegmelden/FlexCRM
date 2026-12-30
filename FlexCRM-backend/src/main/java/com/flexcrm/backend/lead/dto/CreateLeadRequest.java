package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateLeadRequest(
        @NotBlank(message = "First name is required.")
        @Size(max = 100, message = "First name must not exceed 100 characters.")
        String firstName,

        @NotBlank(message = "Last name is required.")
        @Size(max = 100, message = "Last name must not exceed 100 characters.")
        String lastName,

        @Email(message = "Email format is invalid.")
        @Size(max = 254, message = "Email must not exceed 254 characters.")
        String email,

        @Size(max = 200, message = "Company name cannot exceed 200 characters.")
        String companyName,

        @Size(max = 40, message = "Phone cannot exceed 40 characters.")
        String phone,

        @Size(max = 100, message = "Source cannot exceed 100 characters.")
        String source,

        LeadType leadType,

        UUID campaignId,

        @Size(max = 160, message = "Campaign name must not exceed 160 characters.")
        String campaignName,

        UUID ownerUserId
) {
    public CreateLeadRequest(String firstName, String lastName, String email, String companyName,
                             String phone, String source, LeadType leadType, UUID campaignId,
                             String campaignName) {
        this(firstName, lastName, email, companyName, phone, source, leadType, campaignId, campaignName, null);
    }
}
