package com.flexcrm.backend.crm.deal.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateDealRequest(
        @NotNull UUID contactId,
        @NotBlank @Size(max = 200) String title,
        @DecimalMin("0.0") @Digits(integer = 15, fraction = 4) BigDecimal amount,
        @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @NotNull UUID stage,
        @NotNull LocalDate expectedCloseDate,
        UUID sourceLeadId,
        UUID ownerUserId
) {
    public CreateDealRequest(UUID contactId, String title, BigDecimal amount, String currency,
                             UUID stage, LocalDate expectedCloseDate, UUID sourceLeadId) {
        this(contactId, title, amount, currency, stage, expectedCloseDate, sourceLeadId, null);
    }
}
