package com.flexcrm.backend.crm.task;

import com.flexcrm.backend.crm.contact.CrmContactRepository;
import com.flexcrm.backend.crm.deal.CrmDealRepository;
import com.flexcrm.backend.crm.task.dto.*;
import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CrmTaskService {
    private final CrmTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final LeadRepository leadRepository;
    private final CrmContactRepository contactRepository;
    private final CrmDealRepository dealRepository;
    private final Clock clock = Clock.systemUTC();

    public CrmTaskService(CrmTaskRepository taskRepository, UserRepository userRepository,
                          TenantRepository tenantRepository, LeadRepository leadRepository,
                          CrmContactRepository contactRepository, CrmDealRepository dealRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.leadRepository = leadRepository;
        this.contactRepository = contactRepository;
        this.dealRepository = dealRepository;
    }

    @Transactional(readOnly = true)
    public List<CrmTaskResponse> list(FlexCrmPrincipal principal) {
        requirePermission(principal, "tasks.read");
        return taskRepository.findAllByTenant_IdOrderByDueDateAsc(principal.tenantId())
                .stream().map(CrmTaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CrmTaskResponse> myUpcoming(FlexCrmPrincipal principal) {
        requirePermission(principal, "tasks.read");
        return taskRepository.findTop5ByTenant_IdAndAssignedTo_IdAndStatusInOrderByDueDateAsc(
                        principal.tenantId(), principal.userId(),
                        List.of(CrmTaskStatus.OPEN, CrmTaskStatus.IN_PROGRESS))
                .stream().map(CrmTaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CrmTaskResponse> related(FlexCrmPrincipal principal, CrmTaskTargetType targetType, UUID targetId) {
        requirePermission(principal, "tasks.read");
        requireTargetReadPermission(principal, targetType);
        List<CrmTask> tasks = switch (targetType) {
            case LEAD -> {
                leadRepository.findByIdAndTenant_Id(targetId, principal.tenantId())
                        .orElseThrow(() -> notFound("Lead"));
                yield taskRepository.findAllByTenant_IdAndLead_IdOrderByDueDateAsc(principal.tenantId(), targetId);
            }
            case CONTACT -> {
                contactRepository.findByIdAndTenant_Id(targetId, principal.tenantId())
                        .orElseThrow(() -> notFound("Contact"));
                yield taskRepository.findAllByTenant_IdAndContact_IdOrderByDueDateAsc(principal.tenantId(), targetId);
            }
            case DEAL -> {
                dealRepository.findByIdAndTenant_Id(targetId, principal.tenantId())
                        .orElseThrow(() -> notFound("Deal"));
                yield taskRepository.findAllByTenant_IdAndDeal_IdOrderByDueDateAsc(principal.tenantId(), targetId);
            }
        };
        return tasks.stream().map(CrmTaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CrmTaskAssigneeResponse> assignees(FlexCrmPrincipal principal) {
        requireAnyPermission(principal, "tasks.read", "tasks.create");
        return userRepository.findAllByTenant_IdAndStatusOrderByFirstNameAscLastNameAsc(
                        principal.tenantId(), "ACTIVE")
                .stream().map(CrmTaskAssigneeResponse::from).toList();
    }

    @Transactional
    public CrmTaskResponse create(FlexCrmPrincipal principal, SaveCrmTaskRequest request) {
        requirePermission(principal, "tasks.create");
        LocalDateTime now = LocalDateTime.now(clock);
        CrmTask task = new CrmTask();
        task.setId(UUID.randomUUID());
        task.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        task.setCreatedBy(activeUser(principal.tenantId(), principal.userId()));
        applyRequest(task, principal, request);
        task.setStatus(CrmTaskStatus.OPEN);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        return CrmTaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public CrmTaskResponse update(FlexCrmPrincipal principal, UUID taskId, SaveCrmTaskRequest request) {
        requirePermission(principal, "tasks.update");
        CrmTask task = find(principal.tenantId(), taskId);
        if (task.getStatus() == CrmTaskStatus.CANCELLED) {
            throw new IllegalArgumentException("A cancelled task cannot be edited.");
        }
        applyRequest(task, principal, request);
        task.setUpdatedAt(LocalDateTime.now(clock));
        return CrmTaskResponse.from(task);
    }

    @Transactional
    public CrmTaskResponse updateStatus(FlexCrmPrincipal principal, UUID taskId,
                                        UpdateCrmTaskStatusRequest request) {
        requirePermission(principal, "tasks.update");
        CrmTask task = find(principal.tenantId(), taskId);
        LocalDateTime now = LocalDateTime.now(clock);
        task.setStatus(request.status());
        task.setCompletedAt(request.status() == CrmTaskStatus.COMPLETED ? now : null);
        task.setUpdatedAt(now);
        return CrmTaskResponse.from(task);
    }

    @Transactional
    public void delete(FlexCrmPrincipal principal, UUID taskId) {
        requirePermission(principal, "tasks.delete");
        taskRepository.delete(find(principal.tenantId(), taskId));
    }

    private void applyRequest(CrmTask task, FlexCrmPrincipal principal, SaveCrmTaskRequest request) {
        UUID tenantId = principal.tenantId();
        task.setTitle(request.title().trim());
        task.setDescription(clean(request.description()));
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority());
        task.setAssignedTo(activeUser(tenantId, request.assignedToUserId()));
        task.setLead(null);
        task.setContact(null);
        task.setDeal(null);

        if (request.targetType() == null && request.targetId() == null) return;
        if (request.targetType() == null || request.targetId() == null) {
            throw new IllegalArgumentException("Choose both a record type and a record, or leave both empty.");
        }
        switch (request.targetType()) {
            case LEAD -> {
                requireTargetReadPermission(principal, CrmTaskTargetType.LEAD);
                task.setLead(leadRepository.findByIdAndTenant_Id(request.targetId(), tenantId)
                        .orElseThrow(() -> notFound("Lead")));
            }
            case CONTACT -> {
                requireTargetReadPermission(principal, CrmTaskTargetType.CONTACT);
                task.setContact(contactRepository.findByIdAndTenant_Id(request.targetId(), tenantId)
                        .orElseThrow(() -> notFound("Contact")));
            }
            case DEAL -> {
                requireTargetReadPermission(principal, CrmTaskTargetType.DEAL);
                task.setDeal(dealRepository.findByIdAndTenant_Id(request.targetId(), tenantId)
                        .orElseThrow(() -> notFound("Deal")));
            }
        }
    }

    private void requireTargetReadPermission(FlexCrmPrincipal principal, CrmTaskTargetType targetType) {
        String permission = switch (targetType) {
            case LEAD -> "leads.read";
            case CONTACT -> "contacts.read";
            case DEAL -> "deals.read";
        };
        requirePermission(principal, permission);
    }

    private User activeUser(UUID tenantId, UUID userId) {
        User user = userRepository.findById(userId)
                .filter(candidate -> candidate.getTenant().getId().equals(tenantId))
                .orElseThrow(() -> notFound("Workspace employee"));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new IllegalArgumentException("Tasks can only be assigned to active workspace employees.");
        }
        return user;
    }

    private CrmTask find(UUID tenantId, UUID taskId) {
        return taskRepository.findByIdAndTenant_Id(taskId, tenantId)
                .orElseThrow(() -> notFound("Task"));
    }

    private ResponseStatusException notFound(String record) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, record + " was not found in this workspace.");
    }

    private void requirePermission(FlexCrmPrincipal principal, String permission) {
        if (principal == null || !"TENANT".equals(principal.accountType())
                || !principal.permissions().contains(permission)) {
            throw new AccessDeniedException("Your role cannot perform this task action.");
        }
    }

    private void requireAnyPermission(FlexCrmPrincipal principal, String... permissions) {
        if (principal == null || !"TENANT".equals(principal.accountType())
                || java.util.Arrays.stream(permissions).noneMatch(principal.permissions()::contains)) {
            throw new AccessDeniedException("Your role cannot view task assignees.");
        }
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
