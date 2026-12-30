package com.flexcrm.backend.crm.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmCompanyRepository extends JpaRepository<CrmCompany, UUID> {
    List<CrmCompany> findAllByTenant_IdOrderByNameAsc(UUID tenantId);
    List<CrmCompany> findAllByTenant_IdAndOwner_IdOrderByNameAsc(UUID tenantId, UUID ownerId);
    Optional<CrmCompany> findByIdAndTenant_Id(UUID id, UUID tenantId);
    Optional<CrmCompany> findByIdAndTenant_IdAndOwner_Id(UUID id, UUID tenantId, UUID ownerId);
    Optional<CrmCompany> findByTenant_IdAndNameIgnoreCase(UUID tenantId, String name);
    List<CrmCompany> findAllByTenant_IdAndNameIgnoreCaseOrderByNameAsc(UUID tenantId, String name);
    long countByTenant_Id(UUID tenantId);
}
