package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.user.dto.RecordOwnerResponse;

import java.time.LocalDateTime;
import java.util.UUID;

public record LeadResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String companyName,
        String phone,
        String source,
        RecordOwnerResponse owner,
        LocalDateTime createdAt
) {
    public static LeadResponse from(Lead lead) {
        return new LeadResponse(
                lead.getId(),
                lead.getFirstName(),
                lead.getLastName(),
                lead.getEmail(),
                lead.getCompanyName(),
                lead.getPhone(),
                lead.getSource(),
                RecordOwnerResponse.from(lead.getOwner()),
                lead.getCreatedAt()
        );
    }
}
