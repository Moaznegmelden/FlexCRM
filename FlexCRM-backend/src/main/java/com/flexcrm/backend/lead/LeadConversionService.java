package com.flexcrm.backend.lead;

import com.flexcrm.backend.crm.company.CrmCompany;
import com.flexcrm.backend.crm.company.CrmCompanyRepository;
import com.flexcrm.backend.crm.contact.CrmContact;
import com.flexcrm.backend.crm.contact.CrmContactRepository;
import com.flexcrm.backend.crm.contact.dto.CrmContactResponse;
import com.flexcrm.backend.lead.dto.ConvertLeadToContactRequest;
import com.flexcrm.backend.lead.dto.LeadConversionOptionsResponse;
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
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class LeadConversionService {
    private final LeadRepository leadRepository;
    private final CrmContactRepository contactRepository;
    private final CrmCompanyRepository companyRepository;
    private final LeadWorkflowService workflowService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public LeadConversionService(LeadRepository leadRepository, CrmContactRepository contactRepository,
                                 CrmCompanyRepository companyRepository,
                                 LeadWorkflowService workflowService,
                                 TenantRepository tenantRepository, UserRepository userRepository,
                                 CrmRecordAccessService recordAccess) {
        this.leadRepository = leadRepository;
        this.contactRepository = contactRepository;
        this.companyRepository = companyRepository;
        this.workflowService = workflowService;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional(readOnly = true)
    public LeadConversionOptionsResponse options(FlexCrmPrincipal principal, UUID leadId) {
        requirePermission(principal, "leads.update");
        requirePermission(principal, "contacts.read");
        Lead lead = leadRepository.findByIdAndTenant_Id(leadId, principal.tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead was not found."));
        recordAccess.requireWritable(principal, "leads", lead.getOwner().getId());
        recordAccess.requireModuleRead(principal, "contacts");
        String email = clean(lead.getEmail()) == null ? null : lead.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = clean(lead.getPhone());
        List<LeadConversionOptionsResponse.ContactMatch> contacts =
                contactRepository.findConversionMatches(principal.tenantId(), email, phone,
                                recordAccess.ownerFilter(principal, "contacts")).stream()
                        .map(contact -> new LeadConversionOptionsResponse.ContactMatch(
                                contact.getId(), contact.getFirstName() + " " + contact.getLastName(),
                                contact.getEmail(), contact.getPhone(),
                                contact.getCompany() == null ? null : contact.getCompany().getId(),
                                contact.getCompany() == null ? null : contact.getCompany().getName()))
                        .toList();
        String companyName = clean(lead.getCompanyName());
        List<LeadConversionOptionsResponse.CompanyMatch> companies = companyName == null
                || !principal.permissions().contains("companies.read") ? List.of()
                : companyRepository.findAllByTenant_IdAndNameIgnoreCaseOrderByNameAsc(
                                principal.tenantId(), companyName).stream()
                        .filter(company -> recordAccess.canViewAll(principal, "companies")
                                || company.getOwner().getId().equals(principal.userId()))
                        .map(company -> new LeadConversionOptionsResponse.CompanyMatch(company.getId(), company.getName()))
                        .toList();
        return new LeadConversionOptionsResponse(contacts, companies);
    }

    @Transactional
    public CrmContactResponse convertToContact(FlexCrmPrincipal principal, UUID leadId,
                                              ConvertLeadToContactRequest request) {
        requirePermission(principal, "leads.update");
        requirePermission(principal, "contacts.create");
        requirePermission(principal, "contacts.read");
        Lead lead = leadRepository.findByIdAndTenant_IdForConversion(leadId, principal.tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead was not found."));
        recordAccess.requireWritable(principal, "leads", lead.getOwner().getId());

        if (lead.getConvertedContact() == null && lead.getQueueBucket() == LeadQueueBucket.DISQUALIFIED) {
            throw new IllegalArgumentException("A disqualified Lead cannot be converted to a Contact.");
        }
        if (lead.getConvertedContact() != null) {
            lead.setQueueBucket(LeadQueueBucket.CONVERTED);
            lead.setUpdatedAt(LocalDateTime.now(clock));
            return contactResponse(lead.getConvertedContact(), principal.tenantId(), lead.getId());
        }

        ConvertLeadToContactRequest choices = request == null
                ? new ConvertLeadToContactRequest(null, false, null, false, false) : request;
        LocalDateTime now = LocalDateTime.now(clock);
        CrmContact contact;
        if (choices.existingContactId() != null) {
            if (choices.createNewContact()) {
                throw new IllegalArgumentException("Choose an existing Contact or create a new one, not both.");
            }
            contact = contactRepository.findByIdAndTenant_Id(choices.existingContactId(), principal.tenantId())
                    .orElseThrow(() -> new IllegalArgumentException("Choose an existing Contact from this workspace."));
            recordAccess.requireReadable(principal, "contacts", contact.getOwner().getId());
            if (!matchesLead(contact, lead)) {
                throw new IllegalArgumentException("The selected Contact does not match this Lead's email or phone.");
            }
        } else {
            String email = clean(lead.getEmail()) == null ? null : lead.getEmail().trim().toLowerCase(Locale.ROOT);
            List<CrmContact> matches = contactRepository.findConversionMatches(
                    principal.tenantId(), email, clean(lead.getPhone()), recordAccess.ownerFilter(principal, "contacts"));
            if (!matches.isEmpty() && !choices.createNewContact()) {
                throw new IllegalArgumentException("A matching Contact already exists. Choose it, or explicitly confirm creating a separate Contact.");
            }
            contact = CrmContact.createForConversion();
            contact.setId(UUID.randomUUID());
            contact.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
            contact.setCreatedBy(userRepository.getReferenceById(principal.userId()));
            contact.setOwner(lead.getOwner());
            contact.setFirstName(lead.getFirstName());
            contact.setLastName(lead.getLastName());
            contact.setEmail(lead.getEmail());
            contact.setPhone(lead.getPhone());
            contact.setSource(lead.getSource());
            contact.setSourceCampaign(lead.getCampaign());
            contact.setCreatedAt(now);
            contact.setUpdatedAt(now);
        }

        applyCompanyChoice(principal, contact, lead, choices, now);
        CrmContact saved = choices.existingContactId() == null ? contactRepository.save(contact) : contact;
        lead.setConvertedContact(saved);
        lead.setQueueBucket(LeadQueueBucket.CONVERTED);
        lead.setUpdatedAt(now);
        workflowService.qualifyOnContactConversion(principal, lead);
        return contactResponse(saved, principal.tenantId(), lead.getId());
    }

    private void applyCompanyChoice(FlexCrmPrincipal principal, CrmContact contact, Lead lead,
                                    ConvertLeadToContactRequest choices, LocalDateTime now) {
        if (choices.existingCompanyId() != null && choices.createNewCompany()) {
            throw new IllegalArgumentException("Choose an existing company or create a new one, not both.");
        }
        if (choices.skipCompany() && (choices.existingCompanyId() != null || choices.createNewCompany())) {
            throw new IllegalArgumentException("Choose a company action only once.");
        }
        CrmCompany selectedCompany = choices.existingCompanyId() == null ? null
                : findExistingCompany(principal, choices.existingCompanyId());

        if (contact.getCompany() != null) {
            if (selectedCompany != null && !contact.getCompany().getId().equals(selectedCompany.getId())) {
                throw new IllegalArgumentException("The selected Contact already belongs to a different company.");
            }
            if (choices.createNewCompany()) {
                throw new IllegalArgumentException("The selected Contact already belongs to a company.");
            }
            return;
        }
        if (choices.skipCompany()) return;
        if (selectedCompany != null) {
            contact.setCompany(selectedCompany);
            return;
        }

        String companyName = clean(lead.getCompanyName());
        if (companyName == null) return;
        if (choices.createNewCompany()) {
            contact.setCompany(createCompany(principal, companyName, contact.getOwner(), now));
            return;
        }
        if (principal.permissions().contains("companies.read")) {
            List<CrmCompany> matches = companyRepository
                    .findAllByTenant_IdAndNameIgnoreCaseOrderByNameAsc(principal.tenantId(), companyName).stream()
                    .filter(company -> recordAccess.canViewAll(principal, "companies")
                            || company.getOwner().getId().equals(principal.userId()))
                    .toList();
            if (matches.size() > 1) {
                throw new IllegalArgumentException("More than one company has this name. Choose the company to link or create a new company.");
            }
            if (!matches.isEmpty()) {
                contact.setCompany(matches.getFirst());
                return;
            }
        }
        if (principal.permissions().contains("companies.create")) {
            contact.setCompany(createCompany(principal, companyName, contact.getOwner(), now));
        }
    }

    private CrmCompany findExistingCompany(FlexCrmPrincipal principal, UUID id) {
        requirePermission(principal, "companies.read");
        CrmCompany company = companyRepository.findByIdAndTenant_Id(id, principal.tenantId())
                .orElseThrow(() -> new IllegalArgumentException("Choose a company from this workspace."));
        recordAccess.requireReadable(principal, "companies", company.getOwner().getId());
        return company;
    }

    private boolean matchesLead(CrmContact contact, Lead lead) {
        String leadEmail = clean(lead.getEmail());
        String contactEmail = clean(contact.getEmail());
        if (leadEmail != null && contactEmail != null && leadEmail.equalsIgnoreCase(contactEmail)) return true;
        String leadPhone = clean(lead.getPhone());
        String contactPhone = clean(contact.getPhone());
        return leadPhone != null && contactPhone != null && leadPhone.equals(contactPhone);
    }

    private CrmContactResponse contactResponse(CrmContact contact, UUID tenantId, UUID currentLeadId) {
        List<Lead> sourceLeads = new ArrayList<>(leadRepository
                .findAllByConvertedContact_IdAndTenant_IdOrderByUpdatedAtDesc(contact.getId(), tenantId));
        if (sourceLeads.stream().noneMatch(lead -> lead.getId().equals(currentLeadId))) {
            leadRepository.findByIdAndTenant_Id(currentLeadId, tenantId).ifPresent(sourceLeads::addFirst);
        }
        return CrmContactResponse.fromLeads(contact, sourceLeads);
    }

    private CrmCompany createCompany(FlexCrmPrincipal principal, String companyName,
                                    com.flexcrm.backend.user.User owner, LocalDateTime now) {
        requirePermission(principal, "companies.create");
        CrmCompany company = CrmCompany.createFromLeadConversion();
        company.setId(UUID.randomUUID());
        company.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        company.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        company.setOwner(owner);
        company.setName(companyName);
        company.setCreatedAt(now);
        company.setUpdatedAt(now);
        return companyRepository.save(company);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void requirePermission(FlexCrmPrincipal principal, String permission) {
        if (!principal.permissions().contains(permission)) {
            throw new AccessDeniedException("Your role cannot perform this conversion.");
        }
    }
}
