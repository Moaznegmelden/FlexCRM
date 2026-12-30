package com.flexcrm.backend.crm.deal.dto;

import com.flexcrm.backend.crm.deal.DealPipelineStage;

import java.util.UUID;

public record DealPipelineStageResponse(UUID id, String key, String label, int probability, int sortOrder, boolean active) {
    public static DealPipelineStageResponse from(DealPipelineStage stage) {
        return new DealPipelineStageResponse(stage.getId(), stage.getKey(), stage.getLabel(), stage.getProbability(),
                stage.getSortOrder(), stage.isActive());
    }
}
