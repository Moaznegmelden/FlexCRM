package com.flexcrm.backend.campaign;

import com.flexcrm.backend.campaign.dto.CampaignResponse;
import com.flexcrm.backend.campaign.dto.SaveCampaignRequest;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/campaigns")
public class CrmCampaignController {
    private final CrmCampaignService campaignService;

    public CrmCampaignController(CrmCampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    public List<CampaignResponse> list(@AuthenticationPrincipal FlexCrmPrincipal principal) {
        return campaignService.list(principal.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                    @Valid @RequestBody SaveCampaignRequest request) {
        return campaignService.create(principal, request);
    }

    @PutMapping("/{id}")
    public CampaignResponse update(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                   @PathVariable UUID id,
                                   @Valid @RequestBody SaveCampaignRequest request) {
        return campaignService.update(principal, id, request);
    }
}
