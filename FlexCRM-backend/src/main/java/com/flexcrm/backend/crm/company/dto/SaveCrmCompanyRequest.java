package com.flexcrm.backend.crm.company.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveCrmCompanyRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 120) String industry,
        @Size(max = 300) String website,
        @Email @Size(max = 254) String email,
        @Size(max = 40) String phone,
        @Size(max = 120) String city,
        @Size(max = 120) String country,
        java.util.UUID ownerUserId
) {
    public SaveCrmCompanyRequest(String name, String industry, String website, String email,
                                 String phone, String city, String country) {
        this(name, industry, website, email, phone, city, country, null);
    }
}
