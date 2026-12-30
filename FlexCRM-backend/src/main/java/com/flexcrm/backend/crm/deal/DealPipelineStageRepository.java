package com.flexcrm.backend.crm.deal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DealPipelineStageRepository extends JpaRepository<DealPipelineStage, UUID> {
    List<DealPipelineStage> findAllByTenant_IdOrderBySortOrderAsc(UUID tenantId);
    List<DealPipelineStage> findAllByTenant_IdAndActiveTrueOrderBySortOrderAsc(UUID tenantId);
    Optional<DealPipelineStage> findByIdAndTenant_Id(UUID id, UUID tenantId);
    boolean existsByTenant_IdAndLabelIgnoreCase(UUID tenantId, String label);
    long countByTenant_IdAndActiveTrue(UUID tenantId);
}
