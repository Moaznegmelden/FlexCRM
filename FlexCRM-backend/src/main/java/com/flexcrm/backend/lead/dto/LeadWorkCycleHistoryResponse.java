package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadActivity;
import com.flexcrm.backend.lead.LeadCycleOutcome;
import com.flexcrm.backend.lead.LeadType;
import com.flexcrm.backend.lead.LeadWorkCycle;
import com.flexcrm.backend.lead.LeadWorkStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LeadWorkCycleHistoryResponse(
        UUID id,
        LeadType leadType,
        LeadWorkStatus status,
        LeadCycleOutcome outcome,
        UUID campaignId,
        String campaignName,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        String completedBy,
        List<LeadActivityResponse> activities
) {
    public static LeadWorkCycleHistoryResponse from(LeadWorkCycle cycle, List<LeadActivity> activities) {
        String completedBy = cycle.getCompletedBy() == null ? null : displayName(
                cycle.getCompletedBy().getFirstName(), cycle.getCompletedBy().getLastName(),
                cycle.getCompletedBy().getEmail());
        return new LeadWorkCycleHistoryResponse(
                cycle.getId(), cycle.getLeadType(), cycle.getStatus(), cycle.getOutcome(),
                cycle.getCampaign() == null ? null : cycle.getCampaign().getId(),
                cycle.getCampaign() == null ? null : cycle.getCampaign().getName(),
                cycle.getStartedAt(), cycle.getCompletedAt(), completedBy,
                activities.stream().map(LeadActivityResponse::from).toList());
    }

    private static String displayName(String firstName, String lastName, String email) {
        String name = (firstName + " " + lastName).trim();
        return name.isBlank() ? email : name;
    }
}
