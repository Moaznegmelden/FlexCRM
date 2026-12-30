package com.flexcrm.backend.crm.contact;

import com.flexcrm.backend.crm.contact.dto.CrmContactResponse;
import com.flexcrm.backend.crm.contact.dto.SaveCrmContactRequest;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/crm/contacts")
public class CrmContactController {
    private final CrmContactService service;
    public CrmContactController(CrmContactService service) { this.service = service; }

    @GetMapping
    public List<CrmContactResponse> list(@AuthenticationPrincipal FlexCrmPrincipal principal) {
        return service.list(principal);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CrmContactResponse create(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                     @Valid @RequestBody SaveCrmContactRequest request) {
        return service.create(principal, request);
    }
    @PutMapping("/{id}")
    public CrmContactResponse update(@AuthenticationPrincipal FlexCrmPrincipal principal,
                                     @PathVariable UUID id, @Valid @RequestBody SaveCrmContactRequest request) {
        return service.update(principal, id, request);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal FlexCrmPrincipal principal, @PathVariable UUID id) {
        service.delete(principal, id);
    }
}
