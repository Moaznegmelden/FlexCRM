package com.flexcrm.backend.lead.dto;

import com.flexcrm.backend.lead.LeadActivity;
import com.flexcrm.backend.lead.LeadActivityType;

import java.time.LocalDateTime;
import java.util.UUID;

public record LeadActivityResponse(
        UUID id,
        LeadActivityType activityType,
        String result,
        String feedback,
        LocalDateTime createdAt,
        String createdBy
) {
    public static LeadActivityResponse from(LeadActivity activity) {
        String name = (activity.getCreatedBy().getFirstName() + " " + activity.getCreatedBy().getLastName()).trim();
        return new LeadActivityResponse(activity.getId(), activity.getActivityType(), activity.getResult(),
                activity.getFeedback(), activity.getCreatedAt(), name.isBlank() ? activity.getCreatedBy().getEmail() : name);
    }
}
