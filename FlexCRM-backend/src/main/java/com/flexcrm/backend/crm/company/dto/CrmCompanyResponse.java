package com.flexcrm.backend.crm.company.dto;

import com.flexcrm.backend.crm.company.CrmCompany;
import com.flexcrm.backend.user.dto.RecordOwnerResponse;

import java.time.LocalDateTime;
import java.util.UUID;

public record CrmCompanyResponse(
        UUID id, String name, String industry, String website, String email,
        String phone, String city, String country, RecordOwnerResponse owner, LocalDateTime createdAt
) {
    public static CrmCompanyResponse from(CrmCompany company) {
        return new CrmCompanyResponse(company.getId(), company.getName(), company.getIndustry(),
                company.getWebsite(), company.getEmail(), company.getPhone(), company.getCity(),
                company.getCountry(), RecordOwnerResponse.from(company.getOwner()), company.getCreatedAt());
    }
}
