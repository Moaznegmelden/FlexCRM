package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadActivity;
import com.flexcrm.backend.lead.LeadActivityType;
import com.flexcrm.backend.lead.LeadCycleOutcome;
import com.flexcrm.backend.lead.LeadQueueBucket;
import com.flexcrm.backend.lead.LeadType;
import com.flexcrm.backend.lead.LeadWorkCycle;
import com.flexcrm.backend.lead.LeadWorkStatus;
import com.flexcrm.backend.user.dto.RecordOwnerResponse;

import java.time.LocalDateTime;
import java.util.UUID;

public record LeadWorkCycleResponse(
        UUID id,
        UUID leadId,
        String firstName,
        String lastName,
        String email,
        String companyName,
        String phone,
        String source,
        LeadType leadType,
        LeadQueueBucket queueBucket,
        UUID convertedContactId,
        LeadWorkStatus status,
        LeadCycleOutcome outcome,
        UUID campaignId,
        String campaignName,
        RecordOwnerResponse owner,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        String completedBy,
        LeadActivityType latestActionType,
        String latestActionResult,
        String latestFeedback,
        LocalDateTime latestActionAt,
        String latestActionBy,
        long activityCount
) {
    public static LeadWorkCycleResponse from(LeadWorkCycle cycle, LeadActivity latest, long activityCount) {
        var lead = cycle.getLead();
        String completedBy = cycle.getCompletedBy() == null ? null : displayName(
                cycle.getCompletedBy().getFirstName(), cycle.getCompletedBy().getLastName(), cycle.getCompletedBy().getEmail());
        return new LeadWorkCycleResponse(
                cycle.getId(), lead.getId(), lead.getFirstName(), lead.getLastName(), lead.getEmail(),
                lead.getCompanyName(), lead.getPhone(), lead.getSource(), cycle.getLeadType(), lead.getQueueBucket(),
                lead.getConvertedContact() == null ? null : lead.getConvertedContact().getId(), cycle.getStatus(), cycle.getOutcome(),
                lead.getCampaign() == null ? null : lead.getCampaign().getId(),
                lead.getCampaign() == null ? null : lead.getCampaign().getName(),
                RecordOwnerResponse.from(lead.getOwner()), cycle.getStartedAt(),
                cycle.getCompletedAt(), completedBy,
                latest == null ? null : latest.getActivityType(), latest == null ? null : latest.getResult(),
                latest == null ? null : latest.getFeedback(), latest == null ? null : latest.getCreatedAt(),
                latest == null ? null : displayName(latest.getCreatedBy().getFirstName(),
                        latest.getCreatedBy().getLastName(), latest.getCreatedBy().getEmail()), activityCount);
    }

    private static String displayName(String firstName, String lastName, String email) {
        String name = (firstName + " " + lastName).trim();
        return name.isBlank() ? email : name;
    }
}
