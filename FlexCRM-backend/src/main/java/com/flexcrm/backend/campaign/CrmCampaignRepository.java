package com.flexcrm.backend.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmCampaignRepository extends JpaRepository<CrmCampaign, UUID> {
    List<CrmCampaign> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);
    Optional<CrmCampaign> findByIdAndTenant_Id(UUID id, UUID tenantId);
    Optional<CrmCampaign> findByTenant_IdAndNameIgnoreCase(UUID tenantId, String name);
}
