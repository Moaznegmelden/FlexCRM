package com.flexcrm.backend.lead;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID> {

    List<Lead> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);

    List<Lead> findAllByTenant_IdAndOwner_IdOrderByCreatedAtDesc(UUID tenantId, UUID ownerId);

    Optional<Lead> findByIdAndTenant_IdAndOwner_Id(UUID id, UUID tenantId, UUID ownerId);

    Optional<Lead> findByIdAndTenant_Id(UUID id, UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lead from Lead lead left join fetch lead.convertedContact " +
            "where lead.id = :id and lead.tenant.id = :tenantId")
    Optional<Lead> findByIdAndTenant_IdForConversion(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    Optional<Lead> findByConvertedContact_IdAndTenant_Id(UUID contactId, UUID tenantId);
    Optional<Lead> findByIdAndConvertedContact_IdAndTenant_Id(UUID id, UUID contactId, UUID tenantId);
    List<Lead> findAllByConvertedContact_IdInAndTenant_Id(Collection<UUID> contactIds, UUID tenantId);
    List<Lead> findAllByConvertedContact_IdInAndTenant_IdOrderByUpdatedAtDesc(Collection<UUID> contactIds, UUID tenantId);
    List<Lead> findAllByConvertedContact_IdAndTenant_IdOrderByUpdatedAtDesc(UUID contactId, UUID tenantId);


    long countByTenant_Id(UUID tenantId);

    @Query("select count(lead) from Lead lead " +
            "where lead.tenant.id = :tenantId " +
            "and lead.createdAt >= :from and lead.createdAt < :to")
    long countCreatedBetween(
            @Param("tenantId") UUID tenantId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("select year(lead.createdAt), month(lead.createdAt), count(lead) " +
            "from Lead lead where lead.tenant.id = :tenantId " +
            "and lead.createdAt >= :from " +
            "group by year(lead.createdAt), month(lead.createdAt)")
    List<Object[]> countByTenantAndMonthSince(
            @Param("tenantId") UUID tenantId,
            @Param("from") LocalDateTime from
    );

    @Query("select coalesce(nullif(lead.source, ''), 'Direct'), count(lead) " +
            "from Lead lead where lead.tenant.id = :tenantId " +
            "group by coalesce(nullif(lead.source, ''), 'Direct') " +
            "order by count(lead) desc")
    List<Object[]> countByTenantAndSource(@Param("tenantId") UUID tenantId);

    @Transactional
    long deleteAllByTenant_Id(UUID tenantId);
}
