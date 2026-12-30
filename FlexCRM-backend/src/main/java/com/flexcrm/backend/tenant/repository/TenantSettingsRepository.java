package com.flexcrm.backend.tenant.repository;

import com.flexcrm.backend.tenant.entity.TenantSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TenantSettingsRepository
        extends JpaRepository<TenantSettings, UUID> {
}

