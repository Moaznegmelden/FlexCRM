package com.flexcrm.backend.lead.dto;

import java.util.UUID;

public record ConvertLeadToContactRequest(
        UUID existingContactId,
        boolean createNewContact,
        UUID existingCompanyId,
        boolean createNewCompany,
        boolean skipCompany
) { }
