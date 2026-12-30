package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.crm.contact.CrmContact;
import com.flexcrm.backend.crm.contact.CrmContactRepository;
import com.flexcrm.backend.crm.deal.dto.*;
import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.lead.LeadCycleOutcome;
import com.flexcrm.backend.lead.LeadQueueBucket;
import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.lead.LeadWorkflowService;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.security.CrmRecordAccessService;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CrmDealService {
    private final CrmDealRepository dealRepository;
    private final CrmDealActivityRepository activityRepository;
    private final DealPipelineStageRepository stageRepository;
    private final CrmContactRepository contactRepository;
    private final LeadRepository leadRepository;
    private final LeadWorkflowService leadWorkflowService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public CrmDealService(CrmDealRepository dealRepository, CrmDealActivityRepository activityRepository,
                          DealPipelineStageRepository stageRepository,
                          CrmContactRepository contactRepository, LeadRepository leadRepository,
                          LeadWorkflowService leadWorkflowService,
                          TenantRepository tenantRepository, UserRepository userRepository,
                          CrmRecordAccessService recordAccess) {
        this.dealRepository = dealRepository;
        this.activityRepository = activityRepository;
        this.stageRepository = stageRepository;
        this.contactRepository = contactRepository;
        this.leadRepository = leadRepository;
        this.leadWorkflowService = leadWorkflowService;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional(readOnly = true)
    public List<CrmDealResponse> list(FlexCrmPrincipal principal) {
        recordAccess.requireModuleRead(principal, "deals");
        UUID ownerFilter = recordAccess.ownerFilter(principal, "deals");
        return (ownerFilter == null
                ? dealRepository.findAllByTenant_IdOrderByUpdatedAtDesc(principal.tenantId())
                : dealRepository.findAllByTenant_IdAndOwner_IdOrderByUpdatedAtDesc(principal.tenantId(), ownerFilter)).stream()
                .map(CrmDealResponse::from).toList();
    }

    @Transactional
    public CrmDealResponse create(FlexCrmPrincipal principal, CreateDealRequest request) {
        recordAccess.requireCreate(principal, "deals");
        recordAccess.requireModuleRead(principal, "contacts");
        CrmContact contact = contactRepository.findByIdAndTenant_Id(request.contactId(), principal.tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact was not found."));
        recordAccess.requireReadable(principal, "contacts", contact.getOwner().getId());
        LocalDateTime now = LocalDateTime.now(clock);
        CrmDeal deal = new CrmDeal();
        deal.setId(UUID.randomUUID());
        deal.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        deal.setContact(contact);
        deal.setCompany(contact.getCompany());
        Lead sourceLead;
        if (request.sourceLeadId() == null) {
            sourceLead = principal.permissions().contains("leads.read")
                    ? leadRepository.findAllByConvertedContact_IdAndTenant_IdOrderByUpdatedAtDesc(
                            contact.getId(), principal.tenantId()).stream()
                            .filter(lead -> recordAccess.canViewAll(principal, "leads")
                                    || lead.getOwner().getId().equals(principal.userId()))
                            .findFirst().orElse(null)
                    : null;
        } else {
            recordAccess.requireModuleRead(principal, "leads");
            sourceLead = leadRepository.findByIdAndConvertedContact_IdAndTenant_Id(
                            request.sourceLeadId(), contact.getId(), principal.tenantId())
                    .orElseThrow(() -> new IllegalArgumentException("Choose a Lead that was converted to this Contact."));
            recordAccess.requireReadable(principal, "leads", sourceLead.getOwner().getId());
        }
        deal.setSourceLead(sourceLead);
        deal.setCampaign(sourceLead != null && sourceLead.getCampaign() != null
                ? sourceLead.getCampaign() : contact.getSourceCampaign());
        if (deal.getSourceLead() != null) {
            deal.setSourceWorkCycleId(leadWorkflowService.latestCycleId(principal.tenantId(), deal.getSourceLead().getId()));
        }
        deal.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        deal.setOwner(recordAccess.ownerForCreate(principal, "deals", request.ownerUserId(),
                sourceLead == null ? contact.getOwner().getId() : sourceLead.getOwner().getId()));
        deal.setTitle(request.title().trim());
        deal.setAmount(request.amount());
        deal.setCurrency(request.currency() == null || request.currency().isBlank() ? "EGP" : request.currency().toUpperCase());
        deal.setExpectedCloseDate(request.expectedCloseDate());
        deal.setStage(findActiveStage(principal.tenantId(), request.stage()));
        deal.setStatus(DealStatus.OPEN);
        deal.setCreatedAt(now);
        deal.setUpdatedAt(now);
        return CrmDealResponse.from(dealRepository.save(deal));
    }

    @Transactional
    public CrmDealResponse updateExpectedCloseDate(FlexCrmPrincipal principal, UUID id,
                                                   UpdateDealExpectedCloseDateRequest request) {
        CrmDeal deal = findWritable(principal, id);
        if (deal.getStatus() != DealStatus.OPEN) {
            throw new IllegalArgumentException("A closed deal's expected close date cannot be changed.");
        }

        LocalDate nextDate = request.expectedCloseDate();
        LocalDate previousDate = deal.getExpectedCloseDate();
        if (!nextDate.equals(previousDate)) {
            deal.setExpectedCloseDate(nextDate);
            deal.setUpdatedAt(LocalDateTime.now(clock));
            String previousLabel = previousDate == null ? "Not set" : previousDate.toString();
            saveActivity(principal, deal, DealActivityType.NOTE, "EXPECTED_CLOSE_DATE_CHANGE",
                    "Expected close date changed from " + previousLabel + " to " + nextDate + ".");
        }
        return CrmDealResponse.from(deal);
    }

    @Transactional
    public CrmDealResponse updateStage(FlexCrmPrincipal principal, UUID id, UpdateDealStageRequest request) {
        CrmDeal deal = findWritable(principal, id);
        if (deal.getStatus() != DealStatus.OPEN) throw new IllegalArgumentException("A closed deal cannot change stages.");
        DealPipelineStage newStage = findActiveStage(principal.tenantId(), request.stage());
        if (!deal.getStage().getId().equals(newStage.getId())) {
            DealPipelineStage oldStage = deal.getStage();
            deal.setStage(newStage);
            deal.setUpdatedAt(LocalDateTime.now(clock));
            saveActivity(principal, deal, DealActivityType.NOTE, "STAGE_CHANGE",
                    "Stage changed from " + oldStage.getLabel() + " to " + newStage.getLabel() + ".");
        }
        return CrmDealResponse.from(deal);
    }

    @Transactional
    public CrmDealResponse close(FlexCrmPrincipal principal, UUID id, CloseDealRequest request) {
        recordAccess.requireModuleRead(principal, "deals");
        if (request.status() == DealStatus.OPEN) throw new IllegalArgumentException("Choose Won or Lost to close the deal.");
        CrmDeal deal = findWritable(principal, id);
        if (deal.getStatus() != DealStatus.OPEN) throw new IllegalArgumentException("This deal is already closed.");
        if (request.status() == DealStatus.LOST && (request.reason() == null || request.reason().isBlank())) {
            throw new IllegalArgumentException("Add a reason for losing this deal.");
        }
        if (request.returnToLeads() && request.status() != DealStatus.LOST) {
            throw new IllegalArgumentException("Only a lost deal can be returned to the Leads page.");
        }
        if (request.returnToLeads() && deal.getSourceLead() == null) {
            throw new IllegalArgumentException("This contact did not come from a lead, so it cannot be returned to Leads.");
        }
        if (request.returnToLeads()) {
            recordAccess.requireWritable(principal, "leads", deal.getSourceLead().getOwner().getId());
            if (deal.getSourceLead().getQueueBucket() != LeadQueueBucket.CONVERTED) {
                throw new IllegalArgumentException("This Lead is already active in a Leads queue.");
            }
        }
        LocalDateTime now = LocalDateTime.now(clock);
        deal.setStatus(request.status());
        deal.setCloseReason(clean(request.reason()));
        deal.setReturnedToLeads(request.returnToLeads());
        deal.setClosedAt(now);
        deal.setUpdatedAt(now);
        if (deal.getSourceLead() != null && deal.getSourceWorkCycleId() != null) {
            leadWorkflowService.completeForDeal(principal, deal.getSourceWorkCycleId(),
                    request.status() == DealStatus.WON ? LeadCycleOutcome.WON_DEAL : LeadCycleOutcome.LOST_DEAL);
        }
        if (request.returnToLeads()) {
            leadWorkflowService.returnLostLeadToQueue(principal, deal.getSourceLead(), deal.getSourceWorkCycleId());
        }
        String result = request.status() == DealStatus.WON ? "Deal marked Won." : "Deal marked Lost.";
        if (request.returnToLeads()) result += " Lead returned to its source queue.";
        saveActivity(principal, deal, DealActivityType.NOTE, request.status().name(),
                clean(request.reason()) == null ? result : result + " " + request.reason().trim());
        return CrmDealResponse.from(deal);
    }

    @Transactional(readOnly = true)
    public List<DealActivityResponse> activities(FlexCrmPrincipal principal, UUID id) {
        CrmDeal deal = find(principal.tenantId(), id);
        recordAccess.requireReadable(principal, "deals", deal.getOwner().getId());
        return activityRepository.findAllByDeal_IdAndTenant_IdOrderByCreatedAtDesc(id, principal.tenantId()).stream()
                .map(DealActivityResponse::from).toList();
    }

    @Transactional
    public DealActivityResponse logActivity(FlexCrmPrincipal principal, UUID id, CreateDealActivityRequest request) {
        CrmDeal deal = findWritable(principal, id);
        if (deal.getStatus() != DealStatus.OPEN) throw new IllegalArgumentException("A closed deal cannot receive new activities.");
        return DealActivityResponse.from(saveActivity(principal, deal, request.activityType(), clean(request.result()), request.feedback().trim()));
    }

    private CrmDealActivity saveActivity(FlexCrmPrincipal principal, CrmDeal deal,
                                         DealActivityType type, String result, String feedback) {
        CrmDealActivity activity = new CrmDealActivity();
        activity.setId(UUID.randomUUID());
        activity.setTenant(deal.getTenant());
        activity.setDeal(deal);
        activity.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        activity.setActivityType(type);
        activity.setResult(result);
        activity.setFeedback(feedback);
        activity.setCreatedAt(LocalDateTime.now(clock));
        return activityRepository.save(activity);
    }

    private CrmDeal find(UUID tenantId, UUID id) {
        return dealRepository.findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal was not found."));
    }

    private CrmDeal findWritable(FlexCrmPrincipal principal, UUID id) {
        CrmDeal deal = find(principal.tenantId(), id);
        recordAccess.requireWritable(principal, "deals", deal.getOwner().getId());
        return deal;
    }

    private DealPipelineStage findActiveStage(UUID tenantId, UUID stageId) {
        DealPipelineStage stage = stageRepository.findByIdAndTenant_Id(stageId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Choose an active stage from this company's pipeline."));
        if (!stage.isActive()) throw new IllegalArgumentException("Choose an active stage from this company's pipeline.");
        return stage;
    }

    private void requirePermission(FlexCrmPrincipal principal, String permission) {
        if (!principal.permissions().contains(permission)) throw new AccessDeniedException("Your role cannot perform this deal action.");
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
