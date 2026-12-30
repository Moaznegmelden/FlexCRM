package com.flexcrm.backend.lead;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LeadActivityRepository extends JpaRepository<LeadActivity, UUID> {
    List<LeadActivity> findAllByWorkCycle_IdAndTenant_IdOrderByCreatedAtDesc(UUID workCycleId, UUID tenantId);
    List<LeadActivity> findAllByWorkCycle_IdInAndTenant_IdOrderByCreatedAtDesc(List<UUID> cycleIds, UUID tenantId);
}
