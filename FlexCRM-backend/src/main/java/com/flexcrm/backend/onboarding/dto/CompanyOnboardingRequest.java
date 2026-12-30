package com.flexcrm.backend.onboarding.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyOnboardingRequest(
        @NotBlank(message = "Company name is required.")
        @Size(max = 200, message = "Company name cannot exceed 200 characters.")
        String companyName,

        @NotBlank(message = "Company slug is required.")
        @Size(min = 3, max = 100, message = "Slug must be between 3 and 100 characters.")
        @Pattern(
                regexp = "^[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])$",
                message = "Slug can contain only English letters, numbers, and hyphens, and cannot start or end with a hyphen."
        )
        String tenantSlug,

        @NotBlank(message = "Owner first name is required.")
        @Size(max = 100, message = "First name must not exceed 100 characters.")
        String firstName,

        @NotBlank(message = "Owner last name is required.")
        @Size(max = 100, message = "Last name must not exceed 100 characters.")
        String lastName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Email format is invalid.")
        @Size(max = 254, message = "Email must not exceed 254 characters.")
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters.")
        String password
) {
}
