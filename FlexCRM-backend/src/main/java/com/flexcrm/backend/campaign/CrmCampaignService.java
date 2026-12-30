package com.flexcrm.backend.campaign;

import com.flexcrm.backend.campaign.dto.CampaignResponse;
import com.flexcrm.backend.campaign.dto.SaveCampaignRequest;
import com.flexcrm.backend.lead.LeadWorkCycleRepository;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CrmCampaignService {
    private final CrmCampaignRepository campaignRepository;
    private final LeadWorkCycleRepository workCycleRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final Clock clock = Clock.systemUTC();

    public CrmCampaignService(CrmCampaignRepository campaignRepository,
                              LeadWorkCycleRepository workCycleRepository,
                              TenantRepository tenantRepository,
                              UserRepository userRepository) {
        this.campaignRepository = campaignRepository;
        this.workCycleRepository = workCycleRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<CampaignResponse> list(UUID tenantId) {
        return campaignRepository.findAllByTenant_IdOrderByCreatedAtDesc(tenantId).stream()
                .map(campaign -> CampaignResponse.from(campaign,
                        workCycleRepository.countDistinctLeadsByTenantAndCampaign(tenantId, campaign.getId())))
                .toList();
    }

    @Transactional
    public CampaignResponse create(FlexCrmPrincipal principal, SaveCampaignRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        CrmCampaign campaign = new CrmCampaign();
        campaign.setId(UUID.randomUUID());
        campaign.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        campaign.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        campaign.setCreatedAt(now);
        campaign.setUpdatedAt(now);
        apply(campaign, request);
        return response(campaignRepository.save(campaign), principal.tenantId());
    }

    @Transactional
    public CampaignResponse update(FlexCrmPrincipal principal, UUID id, SaveCampaignRequest request) {
        CrmCampaign campaign = campaignRepository.findByIdAndTenant_Id(id, principal.tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign was not found."));
        apply(campaign, request);
        campaign.setUpdatedAt(LocalDateTime.now(clock));
        return response(campaignRepository.save(campaign), principal.tenantId());
    }

    private CampaignResponse response(CrmCampaign campaign, UUID tenantId) {
        return CampaignResponse.from(campaign,
                workCycleRepository.countDistinctLeadsByTenantAndCampaign(tenantId, campaign.getId()));
    }

    private void apply(CrmCampaign campaign, SaveCampaignRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("Campaign end date cannot be before its start date.");
        }
        campaign.setName(request.name().trim());
        campaign.setChannel(clean(request.channel()));
        campaign.setObjective(clean(request.objective()));
        campaign.setStatus(request.status() == null ? CampaignStatus.DRAFT : request.status());
        campaign.setStartDate(request.startDate());
        campaign.setEndDate(request.endDate());
        campaign.setBudget(request.budget());
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
