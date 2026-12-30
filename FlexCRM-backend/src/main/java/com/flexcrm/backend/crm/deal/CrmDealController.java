package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.crm.deal.dto.*;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/crm/deals")
public class CrmDealController {
    private final CrmDealService service;
    public CrmDealController(CrmDealService service) { this.service = service; }

    @GetMapping
    public List<CrmDealResponse> list(@AuthenticationPrincipal FlexCrmPrincipal principal) { return service.list(principal); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CrmDealResponse create(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                  @Valid @RequestBody CreateDealRequest request) { return service.create(principal, request); }

    @PutMapping("/{id}/stage")
    public CrmDealResponse updateStage(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id,
                                       @Valid @RequestBody UpdateDealStageRequest request) { return service.updateStage(principal, id, request); }

    @PutMapping("/{id}/expected-close-date")
    public CrmDealResponse updateExpectedCloseDate(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                                   @PathVariable UUID id,
                                                   @Valid @RequestBody UpdateDealExpectedCloseDateRequest request) {
        return service.updateExpectedCloseDate(principal, id, request);
    }

    @PostMapping("/{id}/close")
    public CrmDealResponse close(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id,
                                 @Valid @RequestBody CloseDealRequest request) { return service.close(principal, id, request); }

    @GetMapping("/{id}/activities")
    public List<DealActivityResponse> activities(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id) {
        return service.activities(principal, id);
    }

    @PostMapping("/{id}/activities")
    @ResponseStatus(HttpStatus.CREATED)
    public DealActivityResponse logActivity(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id,
                                            @Valid @RequestBody CreateDealActivityRequest request) {
        return service.logActivity(principal, id, request);
    }
}
