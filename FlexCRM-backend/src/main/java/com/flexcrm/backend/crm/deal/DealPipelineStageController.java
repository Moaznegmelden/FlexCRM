package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.crm.deal.dto.CreateDealPipelineStageRequest;
import com.flexcrm.backend.crm.deal.dto.DealPipelineStageResponse;
import com.flexcrm.backend.crm.deal.dto.ReorderDealPipelineStagesRequest;
import com.flexcrm.backend.crm.deal.dto.UpdateDealPipelineStageRequest;
import com.flexcrm.backend.crm.deal.dto.UpdateDealPipelineStageStatusRequest;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/crm/deal-stages")
public class DealPipelineStageController {
    private final DealPipelineStageService service;

    public DealPipelineStageController(DealPipelineStageService service) { this.service = service; }

    @GetMapping
    public List<DealPipelineStageResponse> list(@AuthenticationPrincipal FlexCrmPrincipal principal) { return service.list(principal); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DealPipelineStageResponse create(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                            @Valid @RequestBody CreateDealPipelineStageRequest request) {
        return service.create(principal, request);
    }

    @PutMapping("/{id}")
    public DealPipelineStageResponse update(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id,
                                            @Valid @RequestBody UpdateDealPipelineStageRequest request) {
        return service.update(principal, id, request);
    }

    @PutMapping("/order")
    public List<DealPipelineStageResponse> reorder(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                                   @Valid @RequestBody ReorderDealPipelineStagesRequest request) {
        return service.reorder(principal, request);
    }

    @PutMapping("/{id}/active")
    public DealPipelineStageResponse setActive(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id,
                                               @Valid @RequestBody UpdateDealPipelineStageStatusRequest request) {
        return service.setActive(principal, id, request);
    }
}
