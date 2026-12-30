package com.flexcrm.backend.crm.company;

import com.flexcrm.backend.crm.company.dto.CrmCompanyResponse;
import com.flexcrm.backend.crm.company.dto.SaveCrmCompanyRequest;
import com.flexcrm.backend.crm.contact.CrmContactRepository;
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
import java.util.Locale;
import java.util.UUID;

@Service
public class CrmCompanyService {
    private final CrmCompanyRepository companyRepository;
    private final CrmContactRepository contactRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final CrmRecordAccessService recordAccess;
    private final Clock clock = Clock.systemUTC();

    public CrmCompanyService(CrmCompanyRepository companyRepository, CrmContactRepository contactRepository,
                             TenantRepository tenantRepository, UserRepository userRepository,
                             CrmRecordAccessService recordAccess) {
        this.companyRepository = companyRepository;
        this.contactRepository = contactRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.recordAccess = recordAccess;
    }

    @Transactional(readOnly = true)
    public List<CrmCompanyResponse> list(FlexCrmPrincipal principal) {
        recordAccess.requireModuleRead(principal, "companies");
        UUID tenantId = principal.tenantId();
        UUID ownerFilter = recordAccess.ownerFilter(principal, "companies");
        return (ownerFilter == null
                ? companyRepository.findAllByTenant_IdOrderByNameAsc(tenantId)
                : companyRepository.findAllByTenant_IdAndOwner_IdOrderByNameAsc(tenantId, ownerFilter)).stream()
                .map(CrmCompanyResponse::from).toList();
    }

    @Transactional
    public CrmCompanyResponse create(FlexCrmPrincipal principal, SaveCrmCompanyRequest request) {
        recordAccess.requireCreate(principal, "companies");
        LocalDateTime now = LocalDateTime.now(clock);
        CrmCompany company = new CrmCompany();
        company.setId(UUID.randomUUID());
        company.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        company.setCreatedBy(userRepository.getReferenceById(principal.userId()));
        company.setOwner(recordAccess.ownerForCreate(principal, "companies", request.ownerUserId()));
        company.setCreatedAt(now);
        company.setUpdatedAt(now);
        apply(company, request);
        return CrmCompanyResponse.from(companyRepository.save(company));
    }

    @Transactional
    public CrmCompanyResponse update(FlexCrmPrincipal principal, UUID id, SaveCrmCompanyRequest request) {
        CrmCompany company = find(principal.tenantId(), id);
        recordAccess.requireWritable(principal, "companies", company.getOwner().getId());
        apply(company, request);
        company.setOwner(recordAccess.ownerForUpdate(principal, "companies", company.getOwner().getId(), request.ownerUserId()));
        company.setUpdatedAt(LocalDateTime.now(clock));
        return CrmCompanyResponse.from(company);
    }

    @Transactional
    public void delete(FlexCrmPrincipal principal, UUID id) {
        CrmCompany company = find(principal.tenantId(), id);
        recordAccess.requireDeletable(principal, "companies", company.getOwner().getId());
        contactRepository.clearCompanyReference(principal.tenantId(), id);
        companyRepository.delete(company);
    }

    private CrmCompany find(UUID tenantId, UUID id) {
        return companyRepository.findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CRM company was not found."));
    }

    private void apply(CrmCompany company, SaveCrmCompanyRequest request) {
        company.setName(request.name().trim());
        company.setIndustry(clean(request.industry()));
        company.setWebsite(clean(request.website()));
        company.setEmail(clean(request.email()) == null ? null : request.email().trim().toLowerCase(Locale.ROOT));
        company.setPhone(clean(request.phone()));
        company.setCity(clean(request.city()));
        company.setCountry(clean(request.country()));
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
