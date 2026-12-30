package com.flexcrm.backend.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateTenantRequest {


    @NotBlank(message = "Company name is required.")
    @Size(max = 200, message = "Company name cannot exceed 200 characters.")
    private String name;

    @NotBlank(message = "Company slug is required.")
    @Size(min = 3, max = 100, message = "Slug must be between 3 and 100 characters.")
    @Pattern(
            regexp = "^[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])$",
            message = "Slug can contain only English letters, numbers, and hyphens, and cannot start or end with a hyphen."
    )
    private String slug;

    public CreateTenantRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }


}
