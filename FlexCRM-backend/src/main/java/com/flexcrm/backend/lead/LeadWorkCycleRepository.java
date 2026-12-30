package com.flexcrm.backend.lead;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadWorkCycleRepository extends JpaRepository<LeadWorkCycle, UUID> {
    @Query("select cycle from LeadWorkCycle cycle " +
            "join fetch cycle.lead left join fetch cycle.lead.campaign " +
            "where cycle.tenant.id = :tenantId and cycle.status = com.flexcrm.backend.lead.LeadWorkStatus.ACTIVE " +
            "and cycle.lead.queueBucket = :bucket and (:ownerId is null or cycle.lead.owner.id = :ownerId) " +
            "order by cycle.lead.updatedAt desc")
    List<LeadWorkCycle> findQueue(@Param("tenantId") UUID tenantId,
                                  @Param("bucket") LeadQueueBucket bucket,
                                  @Param("ownerId") UUID ownerId);

    @Query("select cycle from LeadWorkCycle cycle " +
            "join fetch cycle.lead left join fetch cycle.lead.campaign " +
            "where cycle.tenant.id = :tenantId and cycle.status = :status and cycle.outcome = :outcome " +
            "and cycle.lead.queueBucket = :bucket and (:ownerId is null or cycle.lead.owner.id = :ownerId) " +
            "order by cycle.completedAt desc")
    List<LeadWorkCycle> findDisqualifiedQueue(@Param("tenantId") UUID tenantId,
                                              @Param("bucket") LeadQueueBucket bucket,
                                              @Param("status") LeadWorkStatus status,
                                              @Param("outcome") LeadCycleOutcome outcome,
                                              @Param("ownerId") UUID ownerId);

    Optional<LeadWorkCycle> findByIdAndTenant_Id(UUID id, UUID tenantId);
    Optional<LeadWorkCycle> findFirstByTenant_IdAndLead_IdAndStatusOrderByStartedAtDesc(
            UUID tenantId, UUID leadId, LeadWorkStatus status);
    List<LeadWorkCycle> findAllByTenant_IdAndLead_IdOrderByStartedAtDesc(UUID tenantId, UUID leadId);
    boolean existsByTenant_IdAndLead_IdAndStatus(UUID tenantId, UUID leadId, LeadWorkStatus status);

    @Query("select count(distinct cycle.lead.id) from LeadWorkCycle cycle " +
            "where cycle.tenant.id = :tenantId and cycle.campaign.id = :campaignId")
    long countDistinctLeadsByTenantAndCampaign(@Param("tenantId") UUID tenantId,
                                               @Param("campaignId") UUID campaignId);
}
