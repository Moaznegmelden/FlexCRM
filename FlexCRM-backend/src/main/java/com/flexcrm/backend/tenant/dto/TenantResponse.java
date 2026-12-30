package com.flexcrm.backend.tenant.dto;

import com.flexcrm.backend.tenant.TenantStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public class TenantResponse {


    private UUID id;
    private String name;
    private String slug;
    private TenantStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TenantResponse() {
    }

    public TenantResponse(
            UUID id,
            String name,
            String slug,
            TenantStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }


}
