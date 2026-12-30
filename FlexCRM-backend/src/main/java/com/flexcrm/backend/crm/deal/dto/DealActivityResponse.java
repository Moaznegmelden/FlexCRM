package com.flexcrm.backend.crm.deal.dto;

import com.flexcrm.backend.crm.deal.CrmDealActivity;
import com.flexcrm.backend.crm.deal.DealActivityType;
import java.time.LocalDateTime;
import java.util.UUID;

public record DealActivityResponse(UUID id, DealActivityType activityType, String result,
                                   String feedback, LocalDateTime createdAt, String createdBy) {
    public static DealActivityResponse from(CrmDealActivity item) {
        String name = (item.getCreatedBy().getFirstName() + " " + item.getCreatedBy().getLastName()).trim();
        return new DealActivityResponse(item.getId(), item.getActivityType(), item.getResult(), item.getFeedback(),
                item.getCreatedAt(), name.isBlank() ? item.getCreatedBy().getEmail() : name);
    }
}
