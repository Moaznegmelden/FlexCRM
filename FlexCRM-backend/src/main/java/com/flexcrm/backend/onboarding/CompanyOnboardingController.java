package com.flexcrm.backend.onboarding;

import com.flexcrm.backend.onboarding.dto.CompanyOnboardingRequest;
import com.flexcrm.backend.onboarding.dto.CompanyOnboardingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding")
public class CompanyOnboardingController {

    private final CompanyOnboardingService onboardingService;

    public CompanyOnboardingController(CompanyOnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyOnboardingResponse onboard(
            @Valid @RequestBody CompanyOnboardingRequest request
    ) {
        return onboardingService.onboard(request);
    }
}
