package com.flexcrm.backend.crm.deal.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateDealStageRequest(@NotNull UUID stage) { }
