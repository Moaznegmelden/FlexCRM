package com.flexcrm.backend.crm.contact;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmContactRepository extends JpaRepository<CrmContact, UUID> {
    List<CrmContact> findAllByTenant_IdOrderByLastNameAscFirstNameAsc(UUID tenantId);
    List<CrmContact> findAllByTenant_IdAndOwner_IdOrderByLastNameAscFirstNameAsc(UUID tenantId, UUID ownerId);
    Optional<CrmContact> findByIdAndTenant_Id(UUID id, UUID tenantId);
    Optional<CrmContact> findByIdAndTenant_IdAndOwner_Id(UUID id, UUID tenantId, UUID ownerId);
    @Query("select distinct contact from CrmContact contact left join fetch contact.company " +
            "where contact.tenant.id = :tenantId and " +
            "(:ownerId is null or contact.owner.id = :ownerId) and " +
            "((:email is not null and lower(contact.email) = :email) or " +
            "(:phone is not null and contact.phone = :phone)) " +
            "order by contact.lastName, contact.firstName")
    List<CrmContact> findConversionMatches(@Param("tenantId") UUID tenantId,
                                           @Param("email") String email,
                                           @Param("phone") String phone,
                                           @Param("ownerId") UUID ownerId);
    long countByTenant_Id(UUID tenantId);

    @Modifying
    @Query("update CrmContact contact set contact.company = null " +
            "where contact.tenant.id = :tenantId and contact.company.id = :companyId")
    int clearCompanyReference(@Param("tenantId") UUID tenantId, @Param("companyId") UUID companyId);
}
