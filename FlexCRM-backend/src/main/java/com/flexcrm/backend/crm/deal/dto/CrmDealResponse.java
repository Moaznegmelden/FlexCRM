package com.flexcrm.backend.crm.deal.dto;

import com.flexcrm.backend.crm.deal.CrmDeal;
import com.flexcrm.backend.crm.deal.DealStatus;
import com.flexcrm.backend.user.dto.RecordOwnerResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CrmDealResponse(UUID id, UUID contactId, String contactName, String contactEmail,
                              String companyName, UUID sourceLeadId, UUID campaignId, String campaignName,
                              String title, BigDecimal amount, String currency, UUID stage,
                              LocalDate expectedCloseDate, String stageKey, String stageName, int stageProbability,
                              DealStatus status, String closeReason, boolean returnedToLeads,
                              RecordOwnerResponse owner,
                              LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime closedAt) {
    public static CrmDealResponse from(CrmDeal deal) {
        var contact = deal.getContact();
        return new CrmDealResponse(deal.getId(), contact.getId(), contact.getFirstName() + " " + contact.getLastName(),
                contact.getEmail(), deal.getCompany() == null ? null : deal.getCompany().getName(),
                deal.getSourceLead() == null ? null : deal.getSourceLead().getId(),
                deal.getCampaign() == null ? null : deal.getCampaign().getId(),
                deal.getCampaign() == null ? null : deal.getCampaign().getName(),
                deal.getTitle(), deal.getAmount(), deal.getCurrency(), deal.getStage().getId(), deal.getExpectedCloseDate(),
                deal.getStage().getKey(), deal.getStage().getLabel(), deal.getStage().getProbability(), deal.getStatus(),
                deal.getCloseReason(), deal.isReturnedToLeads(), RecordOwnerResponse.from(deal.getOwner()),
                deal.getCreatedAt(), deal.getUpdatedAt(), deal.getClosedAt());
    }
}
