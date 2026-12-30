package com.flexcrm.backend.crm.task;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

public interface CrmTaskRepository extends JpaRepository<CrmTask, UUID> {
    List<CrmTask> findAllByTenant_IdOrderByDueDateAsc(UUID tenantId);
    List<CrmTask> findTop5ByTenant_IdAndAssignedTo_IdAndStatusInOrderByDueDateAsc(
            UUID tenantId, UUID assignedToUserId, Collection<CrmTaskStatus> statuses);
    List<CrmTask> findAllByTenant_IdAndLead_IdOrderByDueDateAsc(UUID tenantId, UUID leadId);
    List<CrmTask> findAllByTenant_IdAndContact_IdOrderByDueDateAsc(UUID tenantId, UUID contactId);
    List<CrmTask> findAllByTenant_IdAndDeal_IdOrderByDueDateAsc(UUID tenantId, UUID dealId);
    Optional<CrmTask> findByIdAndTenant_Id(UUID id, UUID tenantId);
}
