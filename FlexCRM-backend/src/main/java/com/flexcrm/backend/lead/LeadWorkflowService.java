package com.flexcrm.backend.lead;

import com.flexcrm.backend.campaign.CampaignStatus;
import com.flexcrm.backend.campaign.CrmCampaign;
import com.flexcrm.backend.campaign.CrmCampaignRepository;
import com.flexcrm.backend.lead.dto.CreateLeadActivityRequest;
import com.flexcrm.backend.lead.dto.DisqualifyLeadRequest;
import com.flexcrm.backend.lead.dto.LeadActivityResponse;
import com.flexcrm.backend.lead.dto.LeadWorkCycleHistoryResponse;
import com.flexcrm.backend.lead.dto.LeadWorkCycleResponse;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.security.CrmRecordAccessService;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LeadWorkflowService {
    private final LeadWorkCycleRepository cycleRepository;
    private final LeadActivityRepository activityRepository;
    private final LeadRepository leadRepository;
    private final CrmCampaignRepository campaignRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public LeadWorkflowService(LeadWorkCycleRepository cycleRepository,
                               LeadActivityRepository activityRepository,
                               LeadRepository leadRepository,
                               CrmCampaignRepository campaignRepository,
                               TenantRepository tenantRepository,
                               UserRepository userRepository,
                               CrmRecordAccessService recordAccess) {
        this.cycleRepository = cycleRepository;
        this.activityRepository = activityRepository;
        this.leadRepository = leadRepository;
        this.campaignRepository = campaignRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional
    public void startInitialCycle(FlexCrmPrincipal principal, Lead lead,
                                  com.flexcrm.backend.lead.dto.CreateLeadRequest request) {
        startCycle(principal, lead, request.leadType(), request.campaignId(), request.campaignName());
    }

    @Transactional(readOnly = true)
    public List<LeadWorkCycleResponse> list(FlexCrmPrincipal principal, LeadQueueBucket bucket) {
        requirePermission(principal, "leads.read");
        if (bucket == LeadQueueBucket.CONVERTED) {
            throw new IllegalArgumentException("Converted leads are available in Contacts.");
        }
        List<LeadWorkCycle> cycles = bucket == LeadQueueBucket.DISQUALIFIED
                ? cycleRepository.findDisqualifiedQueue(principal.tenantId(), bucket,
                        LeadWorkStatus.COMPLETED, LeadCycleOutcome.DISQUALIFIED,
                        recordAccess.ownerFilter(principal, "leads"))
                : cycleRepository.findQueue(principal.tenantId(), bucket,
                        recordAccess.ownerFilter(principal, "leads"));
        if (cycles.isEmpty()) return List.of();

        List<UUID> ids = cycles.stream().map(LeadWorkCycle::getId).toList();
        Map<UUID, List<LeadActivity>> activities = activityRepository
                .findAllByWorkCycle_IdInAndTenant_IdOrderByCreatedAtDesc(ids, principal.tenantId())
                .stream().collect(Collectors.groupingBy(activity -> activity.getWorkCycle().getId(), HashMap::new,
                        Collectors.toCollection(ArrayList::new)));

        return cycles.stream().map(cycle -> {
            List<LeadActivity> history = activities.getOrDefault(cycle.getId(), List.of());
            LeadActivity latest = history.isEmpty() ? null : history.get(0);
            return LeadWorkCycleResponse.from(cycle, latest, history.size());
        }).toList();
    }

    @Transactional(readOnly = true)
    public UUID activeCycleId(UUID tenantId, UUID leadId) {
        return cycleRepository.findFirstByTenant_IdAndLead_IdAndStatusOrderByStartedAtDesc(
                        tenantId, leadId, LeadWorkStatus.ACTIVE)
                .map(LeadWorkCycle::getId)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public UUID latestCycleId(UUID tenantId, UUID leadId) {
        return cycleRepository.findAllByTenant_IdAndLead_IdOrderByStartedAtDesc(tenantId, leadId)
                .stream()
                .findFirst()
                .map(LeadWorkCycle::getId)
                .orElse(null);
    }

    @Transactional
    public void qualifyOnContactConversion(FlexCrmPrincipal principal, Lead lead) {
        UUID cycleId = activeCycleId(principal.tenantId(), lead.getId());
        if (cycleId == null) return;

        LeadWorkCycle cycle = requireCycle(principal.tenantId(), cycleId);
        if (cycle.getStatus() != LeadWorkStatus.ACTIVE) return;

        LocalDateTime now = LocalDateTime.now(clock);
        completeCycle(principal, cycle, LeadCycleOutcome.QUALIFIED);

        LeadActivity activity = new LeadActivity();
        activity.setId(UUID.randomUUID());
        activity.setTenant(cycle.getTenant());
        activity.setWorkCycle(cycle);
        activity.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        activity.setActivityType(LeadActivityType.OUTCOME);
        activity.setResult(LeadCycleOutcome.QUALIFIED.name());
        activity.setFeedback("Lead converted to a Contact.");
        activity.setCreatedAt(now);
        activityRepository.save(activity);
    }

    @Transactional
    public void completeForDeal(FlexCrmPrincipal principal, UUID cycleId, LeadCycleOutcome outcome) {
        if (cycleId == null) return;
        LeadWorkCycle cycle = requireCycle(principal.tenantId(), cycleId);
        if (cycle.getStatus() == LeadWorkStatus.ACTIVE) {
            completeCycle(principal, cycle, outcome);
            return;
        }
        // A Lead cycle is normally completed as Qualified when the Lead becomes a Contact.
        // If that Contact later enters a Deal, the Deal's final result completes the same history.
        if (cycle.getOutcome() == LeadCycleOutcome.QUALIFIED
                && (outcome == LeadCycleOutcome.WON_DEAL || outcome == LeadCycleOutcome.LOST_DEAL)) {
            cycle.setOutcome(outcome);
            cycle.setCompletedBy(userRepository.getReferenceById(principal.userId()));
            cycle.setCompletedAt(LocalDateTime.now(clock));
        }
    }

    @Transactional
    public void returnLostLeadToQueue(FlexCrmPrincipal principal, Lead lead, UUID sourceCycleId) {
        requirePermission(principal, "leads.update");
        recordAccess.requireWritable(principal, "leads", lead.getOwner().getId());
        if (lead.getQueueBucket() != LeadQueueBucket.CONVERTED) {
            throw new IllegalArgumentException("This Lead is already active in a Leads queue.");
        }

        LeadWorkCycle sourceCycle = sourceCycleId == null
                ? cycleRepository.findAllByTenant_IdAndLead_IdOrderByStartedAtDesc(
                        principal.tenantId(), lead.getId()).stream().findFirst().orElse(null)
                : requireCycle(principal.tenantId(), sourceCycleId);
        if (sourceCycle != null && !sourceCycle.getLead().getId().equals(lead.getId())) {
            throw new IllegalArgumentException("The deal is not linked to this Lead's work cycle.");
        }

        if (cycleRepository.existsByTenant_IdAndLead_IdAndStatus(
                principal.tenantId(), lead.getId(), LeadWorkStatus.ACTIVE)) {
            throw new IllegalArgumentException("This Lead already has an active work cycle.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CrmCampaign sourceCampaign = lead.getCampaign() != null
                ? lead.getCampaign()
                : sourceCycle == null ? null : sourceCycle.getCampaign();
        LeadQueueBucket destination = sourceCampaign == null
                ? LeadQueueBucket.COLD_CALLS
                : LeadQueueBucket.PREVIOUS_CAMPAIGNS;
        LeadType nextType = destination == LeadQueueBucket.COLD_CALLS
                ? LeadType.COLD_CALL
                : sourceCycle == null ? LeadType.FRESH : sourceCycle.getLeadType();

        lead.setCampaign(sourceCampaign);
        lead.setQueueBucket(destination);
        lead.setUpdatedAt(now);
        startCycleWithCampaign(principal, lead, nextType, sourceCampaign);
    }

    @Transactional(readOnly = true)
    public List<LeadActivityResponse> activities(FlexCrmPrincipal principal, UUID cycleId) {
        requirePermission(principal, "leads.read");
        LeadWorkCycle cycle = requireCycle(principal.tenantId(), cycleId);
        recordAccess.requireReadable(principal, "leads", cycle.getLead().getOwner().getId());
        return activityRepository.findAllByWorkCycle_IdAndTenant_IdOrderByCreatedAtDesc(cycleId, principal.tenantId())
                .stream().map(LeadActivityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LeadWorkCycleHistoryResponse> history(FlexCrmPrincipal principal, UUID leadId) {
        requirePermission(principal, "leads.read");
        Lead lead = leadRepository.findByIdAndTenant_Id(leadId, principal.tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead was not found."));
        recordAccess.requireReadable(principal, "leads", lead.getOwner().getId());
        List<LeadWorkCycle> cycles = cycleRepository.findAllByTenant_IdAndLead_IdOrderByStartedAtDesc(
                principal.tenantId(), leadId);
        if (cycles.isEmpty()) return List.of();

        List<UUID> cycleIds = cycles.stream().map(LeadWorkCycle::getId).toList();
        Map<UUID, List<LeadActivity>> activitiesByCycle = activityRepository
                .findAllByWorkCycle_IdInAndTenant_IdOrderByCreatedAtDesc(cycleIds, principal.tenantId())
                .stream().collect(Collectors.groupingBy(activity -> activity.getWorkCycle().getId(), HashMap::new,
                        Collectors.toCollection(ArrayList::new)));

        return cycles.stream().map(cycle -> LeadWorkCycleHistoryResponse.from(
                cycle, activitiesByCycle.getOrDefault(cycle.getId(), List.of()))).toList();
    }

    @Transactional
    public LeadActivityResponse logActivity(FlexCrmPrincipal principal, UUID cycleId,
                                            CreateLeadActivityRequest request) {
        LeadWorkCycle cycle = requireCycle(principal.tenantId(), cycleId);
        recordAccess.requireWritable(principal, "leads", cycle.getLead().getOwner().getId());
        if (cycle.getStatus() != LeadWorkStatus.ACTIVE) {
            throw new IllegalArgumentException("This lead is not in an active queue and cannot receive another activity.");
        }
        if (request.activityType() == LeadActivityType.OUTCOME) {
            throw new IllegalArgumentException("A lead activity does not close a deal. Record Won or Lost from the Deal page.");
        }
        requireActivityPermission(principal, request.activityType());
        LeadActivity activity = new LeadActivity();
        activity.setId(UUID.randomUUID());
        activity.setTenant(cycle.getTenant());
        activity.setWorkCycle(cycle);
        activity.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        activity.setActivityType(request.activityType());
        activity.setResult(clean(request.result()));
        activity.setFeedback(request.feedback().trim());
        activity.setCreatedAt(LocalDateTime.now(clock));
        return LeadActivityResponse.from(activityRepository.save(activity));
    }

    @Transactional
    public void disqualify(FlexCrmPrincipal principal, UUID cycleId, DisqualifyLeadRequest request) {
        requirePermission(principal, "leads.update");
        LeadWorkCycle cycle = requireCycle(principal.tenantId(), cycleId);
        recordAccess.requireWritable(principal, "leads", cycle.getLead().getOwner().getId());
        if (cycle.getStatus() != LeadWorkStatus.ACTIVE) {
            throw new IllegalArgumentException("Only an active Lead can be disqualified.");
        }

        Lead lead = cycle.getLead();
        if (lead.getConvertedContact() != null || lead.getQueueBucket() == LeadQueueBucket.CONVERTED) {
            throw new IllegalArgumentException("A converted Lead cannot be disqualified from the Leads queue.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        lead.setQueueBucket(LeadQueueBucket.DISQUALIFIED);
        lead.setUpdatedAt(now);
        cycle.setStatus(LeadWorkStatus.COMPLETED);
        cycle.setOutcome(LeadCycleOutcome.DISQUALIFIED);
        cycle.setCompletedBy(userRepository.getReferenceById(principal.userId()));
        cycle.setCompletedAt(now);

        LeadActivity activity = new LeadActivity();
        activity.setId(UUID.randomUUID());
        activity.setTenant(cycle.getTenant());
        activity.setWorkCycle(cycle);
        activity.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        activity.setActivityType(LeadActivityType.OUTCOME);
        activity.setResult(LeadCycleOutcome.DISQUALIFIED.name());
        activity.setFeedback(request.reason().trim());
        activity.setCreatedAt(now);
        activityRepository.save(activity);
    }

    private LeadWorkCycleResponse startCycle(FlexCrmPrincipal principal, Lead lead,
                                             LeadType requestedType, UUID campaignId, String campaignName) {
        CrmCampaign campaign = resolveCampaign(principal.tenantId(), campaignId, campaignName);
        return startCycleWithCampaign(principal, lead, requestedType, campaign);
    }

    private LeadWorkCycleResponse startCycleWithCampaign(FlexCrmPrincipal principal, Lead lead,
                                                         LeadType requestedType, CrmCampaign campaign) {
        if (cycleRepository.existsByTenant_IdAndLead_IdAndStatus(
                principal.tenantId(), lead.getId(), LeadWorkStatus.ACTIVE)) {
            throw new IllegalArgumentException("This lead already has an active work cycle.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LeadWorkCycle cycle = new LeadWorkCycle();
        cycle.setId(UUID.randomUUID());
        cycle.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        cycle.setLead(lead);
        cycle.setCampaign(campaign);
        lead.setCampaign(campaign);
        cycle.setLeadType(requestedType == null ? LeadType.FRESH : requestedType);
        cycle.setStatus(LeadWorkStatus.ACTIVE);
        cycle.setStartedBy(userRepository.getReferenceById(principal.userId()));
        cycle.setStartedAt(now);
        LeadWorkCycle saved = cycleRepository.save(cycle);
        return LeadWorkCycleResponse.from(saved, null, 0);
    }

    private void completeCycle(FlexCrmPrincipal principal, LeadWorkCycle cycle, LeadCycleOutcome outcome) {
        cycle.setStatus(LeadWorkStatus.COMPLETED);
        cycle.setOutcome(outcome);
        cycle.setCompletedBy(userRepository.getReferenceById(principal.userId()));
        cycle.setCompletedAt(LocalDateTime.now(clock));
    }

    private CrmCampaign resolveCampaign(UUID tenantId, UUID campaignId, String campaignName) {
        if (campaignId != null && campaignName != null && !campaignName.isBlank()) {
            throw new IllegalArgumentException("Choose a campaign by either its ID or its name, not both.");
        }
        CrmCampaign campaign = null;
        if (campaignId != null) {
            campaign = campaignRepository.findByIdAndTenant_Id(campaignId, tenantId)
                    .orElseThrow(() -> new IllegalArgumentException("Choose a campaign from this workspace."));
        } else if (campaignName != null && !campaignName.isBlank()) {
            campaign = campaignRepository.findByTenant_IdAndNameIgnoreCase(tenantId, campaignName.trim())
                    .orElseThrow(() -> new IllegalArgumentException("Campaign '" + campaignName.trim() + "' was not found in this workspace."));
        }
        if (campaign != null && (campaign.getStatus() == CampaignStatus.COMPLETED
                || campaign.getStatus() == CampaignStatus.ARCHIVED)) {
            throw new IllegalArgumentException("Choose a campaign that is still open.");
        }
        return campaign;
    }

    private LeadWorkCycle requireCycle(UUID tenantId, UUID cycleId) {
        return cycleRepository.findByIdAndTenant_Id(cycleId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead work cycle was not found."));
    }

    private void requireActivityPermission(FlexCrmPrincipal principal, LeadActivityType type) {
        String permission = switch (type) {
            case CALL -> "activities.calls.create";
            case NOTE, OUTCOME -> "activities.notes.create";
            case FOLLOW_UP -> "tasks.create";
        };
        requirePermission(principal, permission);
    }

    private void requirePermission(FlexCrmPrincipal principal, String permission) {
        if (!principal.permissions().contains(permission)) {
            throw new AccessDeniedException("Your role cannot perform this action.");
        }
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
