package com.flexcrm.backend.crm.task;

import com.flexcrm.backend.crm.task.dto.*;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/crm/tasks")
public class CrmTaskController {
    private final CrmTaskService service;

    public CrmTaskController(CrmTaskService service) {
        this.service = service;
    }

    @GetMapping
    public List<CrmTaskResponse> list(@AuthenticationPrincipal FlexCrmPrincipal principal) {
        return service.list(principal);
    }

    @GetMapping("/my-upcoming")
    public List<CrmTaskResponse> myUpcoming(@AuthenticationPrincipal FlexCrmPrincipal principal) {
        return service.myUpcoming(principal);
    }

    @GetMapping("/related/{targetType}/{targetId}")
    public List<CrmTaskResponse> related(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                         @PathVariable CrmTaskTargetType targetType,
                                         @PathVariable UUID targetId) {
        return service.related(principal, targetType, targetId);
    }

    @GetMapping("/assignees")
    public List<CrmTaskAssigneeResponse> assignees(@AuthenticationPrincipal FlexCrmPrincipal principal) {
        return service.assignees(principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CrmTaskResponse create(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                  @Valid @RequestBody SaveCrmTaskRequest request) {
        return service.create(principal, request);
    }

    @PutMapping("/{id}")
    public CrmTaskResponse update(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                  @PathVariable UUID id,
                                  @Valid @RequestBody SaveCrmTaskRequest request) {
        return service.update(principal, id, request);
    }

    @PutMapping("/{id}/status")
    public CrmTaskResponse updateStatus(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                        @PathVariable UUID id,
                                        @Valid @RequestBody UpdateCrmTaskStatusRequest request) {
        return service.updateStatus(principal, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id) {
        service.delete(principal, id);
    }
}
