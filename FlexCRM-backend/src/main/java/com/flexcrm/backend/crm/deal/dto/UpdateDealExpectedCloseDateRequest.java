package com.flexcrm.backend.crm.deal.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdateDealExpectedCloseDateRequest(@NotNull LocalDate expectedCloseDate) { }
