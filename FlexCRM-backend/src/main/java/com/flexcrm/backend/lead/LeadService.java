package com.flexcrm.backend.lead;

import com.flexcrm.backend.lead.dto.CreateLeadRequest;
import com.flexcrm.backend.lead.dto.LeadResponse;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.security.CrmRecordAccessService;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class LeadService {

    private final LeadRepository leadRepository;
    private final LeadWorkflowService leadWorkflowService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public LeadService(
            LeadRepository leadRepository,
            LeadWorkflowService leadWorkflowService,
            TenantRepository tenantRepository,
            UserRepository userRepository,
            CrmRecordAccessService recordAccess
    ) {
        this.leadRepository = leadRepository;
        this.leadWorkflowService = leadWorkflowService;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional(readOnly = true)
    public List<LeadResponse> listForUser(FlexCrmPrincipal principal) {
        requirePermission(principal, "leads.read");
        UUID ownerFilter = recordAccess.ownerFilter(principal, "leads");
        List<Lead> leads = ownerFilter == null
                ? leadRepository.findAllByTenant_IdOrderByCreatedAtDesc(principal.tenantId())
                : leadRepository.findAllByTenant_IdAndOwner_IdOrderByCreatedAtDesc(principal.tenantId(), ownerFilter);
        return leads
                .stream()
                .map(LeadResponse::from)
                .toList();
    }

    @Transactional
    public LeadResponse createForUser(
            FlexCrmPrincipal principal,
            CreateLeadRequest request
    ) {
        requirePermission(principal, "leads.create");
        return LeadResponse.from(createLead(principal, request));
    }

    @Transactional
    public List<LeadResponse> importForUser(
            FlexCrmPrincipal principal,
            List<CreateLeadRequest> requests
    ) {
        if (!principal.permissions().contains("leads.create")) {
            throw new AccessDeniedException("Your role cannot create leads.");
        }
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("The import file has no lead rows.");
        }
        if (requests.size() > 500) {
            throw new IllegalArgumentException("Import is limited to 500 leads at a time.");
        }
        return requests.stream()
                .map(request -> LeadResponse.from(createLead(principal, request)))
                .toList();
    }

    private Lead createLead(FlexCrmPrincipal principal, CreateLeadRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        Lead lead = new Lead();
        lead.setId(UUID.randomUUID());
        lead.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        lead.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        lead.setOwner(recordAccess.ownerForCreate(principal, "leads", request.ownerUserId()));
        lead.setFirstName(request.firstName().trim());
        lead.setLastName(request.lastName().trim());
        lead.setEmail(normalizeOptionalEmail(request.email()));
        lead.setCompanyName(normalizeOptionalText(request.companyName()));
        lead.setPhone(normalizeOptionalText(request.phone()));
        lead.setSource(normalizeOptionalText(request.source()));
        LeadType type = request.leadType() == null ? LeadType.FRESH : request.leadType();
        lead.setQueueBucket(type == LeadType.FRESH ? LeadQueueBucket.FRESH_LEADS : LeadQueueBucket.COLD_CALLS);
        lead.setCreatedAt(now);
        lead.setUpdatedAt(now);

        Lead savedLead = leadRepository.save(lead);
        leadWorkflowService.startInitialCycle(principal, savedLead, request);
        return savedLead;
    }

    private String normalizeOptionalEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private void requirePermission(FlexCrmPrincipal principal, String permission) {
        if (!principal.permissions().contains(permission)) {
            throw new AccessDeniedException("Your role cannot perform this lead action.");
        }
    }
}
