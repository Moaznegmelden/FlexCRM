package com.flexcrm.backend.crm.deal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmDealRepository extends JpaRepository<CrmDeal, UUID> {
    List<CrmDeal> findAllByTenant_IdOrderByUpdatedAtDesc(UUID tenantId);
    List<CrmDeal> findAllByTenant_IdAndOwner_IdOrderByUpdatedAtDesc(UUID tenantId, UUID ownerId);
    Optional<CrmDeal> findByIdAndTenant_Id(UUID id, UUID tenantId);
    Optional<CrmDeal> findByIdAndTenant_IdAndOwner_Id(UUID id, UUID tenantId, UUID ownerId);
    boolean existsByTenant_IdAndStage_IdAndStatus(UUID tenantId, UUID stageId, DealStatus status);
    long countByTenant_IdAndStatus(UUID tenantId, DealStatus status);
    long countByTenant_IdAndStatusAndExpectedCloseDateIsNull(UUID tenantId, DealStatus status);

    @Query(value = "select year(deal.expected_close_date), month(deal.expected_close_date), stage.probability, " +
            "deal.currency, count_big(*), sum(deal.amount) " +
            "from dbo.crm_deals deal join dbo.crm_deal_stages stage " +
            "on stage.tenant_id = deal.tenant_id and stage.id = deal.stage " +
            "where deal.tenant_id = :tenantId and deal.status = 'OPEN' " +
            "and deal.expected_close_date >= :fromDate " +
            "group by year(deal.expected_close_date), month(deal.expected_close_date), stage.probability, deal.currency " +
            "order by year(deal.expected_close_date), month(deal.expected_close_date), deal.currency", nativeQuery = true)
    List<Object[]> summarizeOpenPipelineByCloseMonth(@Param("tenantId") UUID tenantId,
                                                      @Param("fromDate") LocalDate fromDate);

    @Query(value = "select stage.probability, deal.currency, count_big(*), sum(deal.amount) " +
            "from dbo.crm_deals deal join dbo.crm_deal_stages stage " +
            "on stage.tenant_id = deal.tenant_id and stage.id = deal.stage " +
            "where deal.tenant_id = :tenantId and deal.status = 'OPEN' " +
            "and deal.expected_close_date < :beforeDate " +
            "group by stage.probability, deal.currency", nativeQuery = true)
    List<Object[]> summarizeOverdueOpenDeals(@Param("tenantId") UUID tenantId,
                                             @Param("beforeDate") LocalDate beforeDate);

    @Query("select stage.id, stage.label, stage.probability, deal.currency, count(deal.id), sum(deal.amount) " +
            "from CrmDeal deal join deal.stage stage " +
            "where deal.tenant.id = :tenantId and deal.status = :status " +
            "group by stage.id, stage.label, stage.probability, stage.sortOrder, deal.currency " +
            "order by stage.sortOrder")
    List<Object[]> summarizeOpenPipeline(@Param("tenantId") UUID tenantId, @Param("status") DealStatus status);
}
