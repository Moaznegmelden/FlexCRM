package com.flexcrm.backend.crm.deal;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CrmDealActivityRepository extends JpaRepository<CrmDealActivity, UUID> {
    List<CrmDealActivity> findAllByDeal_IdAndTenant_IdOrderByCreatedAtDesc(UUID dealId, UUID tenantId);
}
