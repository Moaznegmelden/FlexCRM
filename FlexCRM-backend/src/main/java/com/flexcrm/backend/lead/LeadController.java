package com.flexcrm.backend.lead;

import com.flexcrm.backend.lead.dto.CreateLeadRequest;
import com.flexcrm.backend.lead.dto.CreateLeadActivityRequest;
import com.flexcrm.backend.lead.dto.LeadActivityResponse;
import com.flexcrm.backend.lead.dto.LeadResponse;
import com.flexcrm.backend.lead.dto.LeadWorkCycleResponse;
import com.flexcrm.backend.lead.dto.LeadWorkCycleHistoryResponse;
import com.flexcrm.backend.lead.dto.DisqualifyLeadRequest;
import com.flexcrm.backend.lead.dto.ConvertLeadToContactRequest;
import com.flexcrm.backend.lead.dto.LeadConversionOptionsResponse;
import com.flexcrm.backend.crm.contact.dto.CrmContactResponse;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;
    private final LeadWorkflowService workflowService;
    private final LeadConversionService conversionService;

    public LeadController(LeadService leadService, LeadWorkflowService workflowService,
                          LeadConversionService conversionService) {
        this.leadService = leadService;
        this.workflowService = workflowService;
        this.conversionService = conversionService;
    }

    @GetMapping
    public List<LeadResponse> list(
            @AuthenticationPrincipal FlexCrmPrincipal principal
    ) {
        return leadService.listForUser(principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeadResponse create(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @Valid @RequestBody CreateLeadRequest request
    ) {
        return leadService.createForUser(principal, request);
    }

    @PostMapping("/import")
    public List<LeadResponse> importLeads(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @Valid @RequestBody List<@Valid CreateLeadRequest> requests
    ) {
        return leadService.importForUser(principal, requests);
    }

    @GetMapping("/work-cycles")
    public List<LeadWorkCycleResponse> workCycles(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @RequestParam(defaultValue = "FRESH_LEADS") LeadQueueBucket bucket
    ) {
        return workflowService.list(principal, bucket);
    }

    @GetMapping("/{leadId}/conversion-options")
    public LeadConversionOptionsResponse conversionOptions(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable java.util.UUID leadId
    ) {
        return conversionService.options(principal, leadId);
    }

    @PostMapping("/{leadId}/convert-to-contact")
    public CrmContactResponse convertToContact(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                               @PathVariable java.util.UUID leadId,
                                               @RequestBody(required = false) ConvertLeadToContactRequest request) {
        return conversionService.convertToContact(principal, leadId, request);
    }

    @GetMapping("/work-cycles/{cycleId}/activities")
    public List<LeadActivityResponse> activities(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable java.util.UUID cycleId
    ) {
        return workflowService.activities(principal, cycleId);
    }

    @GetMapping("/{leadId}/history")
    public List<LeadWorkCycleHistoryResponse> history(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable java.util.UUID leadId
    ) {
        return workflowService.history(principal, leadId);
    }

    @PostMapping("/work-cycles/{cycleId}/activities")
    @ResponseStatus(HttpStatus.CREATED)
    public LeadActivityResponse logActivity(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable java.util.UUID cycleId,
            @Valid @RequestBody CreateLeadActivityRequest request
    ) {
        return workflowService.logActivity(principal, cycleId, request);
    }

    @PostMapping("/work-cycles/{cycleId}/disqualify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disqualify(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @PathVariable java.util.UUID cycleId,
            @Valid @RequestBody DisqualifyLeadRequest request
    ) {
        workflowService.disqualify(principal, cycleId, request);
    }

}
