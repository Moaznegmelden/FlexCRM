package com.flexcrm.backend.crm.contact.dto;

import com.flexcrm.backend.crm.contact.CrmContact;
import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.user.dto.RecordOwnerResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record CrmContactResponse(
        UUID id, UUID sourceLeadId, String firstName, String lastName, String jobTitle, String email,
        String phone, String source, UUID companyId, String companyName,
        UUID sourceCampaignId, String sourceCampaignName, LocalDateTime createdAt,
        List<UUID> sourceLeadIds, List<SourceLeadSummary> sourceLeads,
        RecordOwnerResponse owner
) {
    public record SourceLeadSummary(UUID id, String name) { }

    public static CrmContactResponse from(CrmContact contact) {
        return from(contact, null);
    }

    public static CrmContactResponse from(CrmContact contact, UUID sourceLeadId) {
        return from(contact, sourceLeadId, sourceLeadId == null ? List.of() : List.of(sourceLeadId));
    }

    public static CrmContactResponse from(CrmContact contact, UUID sourceLeadId, List<UUID> sourceLeadIds) {
        return new CrmContactResponse(contact.getId(), sourceLeadId, contact.getFirstName(), contact.getLastName(),
                contact.getJobTitle(), contact.getEmail(), contact.getPhone(), contact.getSource(),
                contact.getCompany() == null ? null : contact.getCompany().getId(),
                contact.getCompany() == null ? null : contact.getCompany().getName(),
                contact.getSourceCampaign() == null ? null : contact.getSourceCampaign().getId(),
                contact.getSourceCampaign() == null ? null : contact.getSourceCampaign().getName(), contact.getCreatedAt(),
                sourceLeadIds == null ? List.of() : List.copyOf(sourceLeadIds), List.of(),
                RecordOwnerResponse.from(contact.getOwner()));
    }

    public static CrmContactResponse fromLeads(CrmContact contact, List<Lead> leads) {
        List<Lead> sourceLeads = leads == null ? List.of() : List.copyOf(leads);
        List<UUID> sourceLeadIds = sourceLeads.stream().map(Lead::getId).toList();
        UUID latestLeadId = sourceLeadIds.isEmpty() ? null : sourceLeadIds.getFirst();
        CrmContactResponse base = from(contact, latestLeadId, sourceLeadIds);
        return new CrmContactResponse(base.id(), base.sourceLeadId(), base.firstName(), base.lastName(),
                base.jobTitle(), base.email(), base.phone(), base.source(), base.companyId(), base.companyName(),
                base.sourceCampaignId(), base.sourceCampaignName(), base.createdAt(), base.sourceLeadIds(),
                sourceLeads.stream().map(lead -> new SourceLeadSummary(lead.getId(),
                        (lead.getFirstName() + " " + lead.getLastName()).trim())).toList(), base.owner());
    }
}
