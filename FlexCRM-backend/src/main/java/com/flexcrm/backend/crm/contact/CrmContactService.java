package com.flexcrm.backend.crm.contact;

import com.flexcrm.backend.crm.company.CrmCompany;
import com.flexcrm.backend.crm.company.CrmCompanyRepository;
import com.flexcrm.backend.crm.contact.dto.CrmContactResponse;
import com.flexcrm.backend.crm.contact.dto.SaveCrmContactRequest;
import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.security.CrmRecordAccessService;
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
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CrmContactService {
    private final CrmContactRepository contactRepository;
    private final CrmCompanyRepository companyRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final LeadRepository leadRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public CrmContactService(CrmContactRepository contactRepository, CrmCompanyRepository companyRepository,
                             TenantRepository tenantRepository, UserRepository userRepository,
                             LeadRepository leadRepository, CrmRecordAccessService recordAccess) {
        this.contactRepository = contactRepository;
        this.companyRepository = companyRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.leadRepository = leadRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional(readOnly = true)
    public List<CrmContactResponse> list(FlexCrmPrincipal principal) {
        recordAccess.requireModuleRead(principal, "contacts");
        UUID tenantId = principal.tenantId();
        UUID ownerFilter = recordAccess.ownerFilter(principal, "contacts");
        List<CrmContact> contacts = ownerFilter == null
                ? contactRepository.findAllByTenant_IdOrderByLastNameAscFirstNameAsc(tenantId)
                : contactRepository.findAllByTenant_IdAndOwner_IdOrderByLastNameAscFirstNameAsc(tenantId, ownerFilter);
        if (contacts.isEmpty()) return List.of();
        List<UUID> contactIds = contacts.stream().map(CrmContact::getId).toList();
        Map<UUID, List<Lead>> leadsByContactId = leadRepository
                .findAllByConvertedContact_IdInAndTenant_IdOrderByUpdatedAtDesc(contactIds, tenantId).stream()
                .filter(lead -> recordAccess.canRead(principal, "leads", lead.getOwner().getId()))
                .collect(Collectors.groupingBy(lead -> lead.getConvertedContact().getId()));
        return contacts.stream()
                .map(contact -> CrmContactResponse.fromLeads(contact,
                        leadsByContactId.getOrDefault(contact.getId(), List.of())))
                .toList();
    }

    @Transactional
    public CrmContactResponse create(FlexCrmPrincipal principal, SaveCrmContactRequest request) {
        recordAccess.requireCreate(principal, "contacts");
        LocalDateTime now = LocalDateTime.now(clock);
        CrmContact contact = new CrmContact();
        contact.setId(UUID.randomUUID());
        contact.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        contact.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        contact.setOwner(recordAccess.ownerForCreate(principal, "contacts", request.ownerUserId()));
        contact.setCreatedAt(now);
        contact.setUpdatedAt(now);
        apply(contact, principal, request);
        return response(contactRepository.save(contact), principal);
    }

    @Transactional
    public CrmContactResponse update(FlexCrmPrincipal principal, UUID id, SaveCrmContactRequest request) {
        CrmContact contact = find(principal.tenantId(), id);
        recordAccess.requireWritable(principal, "contacts", contact.getOwner().getId());
        apply(contact, principal, request);
        contact.setOwner(recordAccess.ownerForUpdate(principal, "contacts", contact.getOwner().getId(), request.ownerUserId()));
        contact.setUpdatedAt(LocalDateTime.now(clock));
        return response(contact, principal);
    }

    @Transactional
    public void delete(FlexCrmPrincipal principal, UUID id) {
        CrmContact contact = find(principal.tenantId(), id);
        recordAccess.requireDeletable(principal, "contacts", contact.getOwner().getId());
        contactRepository.delete(contact);
    }

    private CrmContact find(UUID tenantId, UUID id) {
        return contactRepository.findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact was not found."));
    }

    private CrmContactResponse response(CrmContact contact, FlexCrmPrincipal principal) {
        List<Lead> sourceLeads = leadRepository
                .findAllByConvertedContact_IdAndTenant_IdOrderByUpdatedAtDesc(contact.getId(), principal.tenantId()).stream()
                .filter(lead -> recordAccess.canRead(principal, "leads", lead.getOwner().getId()))
                .toList();
        return CrmContactResponse.fromLeads(contact, sourceLeads);
    }

    private void apply(CrmContact contact, FlexCrmPrincipal principal, SaveCrmContactRequest request) {
        UUID tenantId = principal.tenantId();
        contact.setFirstName(request.firstName().trim());
        contact.setLastName(request.lastName().trim());
        contact.setJobTitle(clean(request.jobTitle()));
        contact.setEmail(clean(request.email()) == null ? null : request.email().trim().toLowerCase(Locale.ROOT));
        contact.setPhone(clean(request.phone()));
        contact.setSource(clean(request.source()));
        if (request.companyId() == null) {
            contact.setCompany(null);
        } else {
            CrmCompany company = companyRepository.findByIdAndTenant_Id(request.companyId(), tenantId)
                    .orElseThrow(() -> new IllegalArgumentException("Choose a company from this workspace."));
            recordAccess.requireReadable(principal, "companies", company.getOwner().getId());
            contact.setCompany(company);
        }
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
