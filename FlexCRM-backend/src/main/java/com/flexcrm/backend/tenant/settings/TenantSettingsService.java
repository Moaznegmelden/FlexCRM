package com.flexcrm.backend.tenant.settings;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.entity.TenantSettings;
import com.flexcrm.backend.tenant.repository.TenantSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class TenantSettingsService {

    private final TenantSettingsRepository tenantSettingsRepository;

    public TenantSettingsService(
            TenantSettingsRepository tenantSettingsRepository) {
        this.tenantSettingsRepository = tenantSettingsRepository;
    }

    @Transactional
    public TenantSettings createDefaultSettings(Tenant tenant) {
        TenantSettings settings = new TenantSettings();

        settings.setTenant(tenant);
        settings.setDefaultLanguage("en");
        settings.setDefaultCurrency("USD");
        settings.setDefaultTimezone("UTC");

        LocalDateTime now = LocalDateTime.now(Clock.systemUTC());
        settings.setCreatedAt(now);
        settings.setUpdatedAt(now);

        return tenantSettingsRepository.save(settings);
    }
}

