package com.flexcrm.backend.crm.contact.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SaveCrmContactRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Size(max = 120) String jobTitle,
        @Email @Size(max = 254) String email,
        @Size(max = 40) String phone,
        @Size(max = 100) String source,
        UUID companyId,
        UUID ownerUserId
) {
    public SaveCrmContactRequest(String firstName, String lastName, String jobTitle, String email,
                                 String phone, String source, UUID companyId) {
        this(firstName, lastName, jobTitle, email, phone, source, companyId, null);
    }
}
