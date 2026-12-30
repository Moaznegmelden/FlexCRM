package com.flexcrm.backend.lead.dto;

import java.util.List;
import java.util.UUID;

public record LeadConversionOptionsResponse(
        List<ContactMatch> contactMatches,
        List<CompanyMatch> companyMatches
) {
    public record ContactMatch(
            UUID id,
            String name,
            String email,
            String phone,
            UUID companyId,
            String companyName
    ) { }

    public record CompanyMatch(UUID id, String name) { }
}
