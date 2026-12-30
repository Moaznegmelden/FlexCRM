package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.tenant.entity.Tenant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class DealPipelineStageProvisioningService {
    private static final List<DefaultStage> DEFAULTS = List.of(
            new DefaultStage("QUALIFICATION", "Qualification", 20),
            new DefaultStage("NEEDS_ANALYSIS", "Needs analysis", 40),
            new DefaultStage("PROPOSAL", "Proposal", 60),
            new DefaultStage("NEGOTIATION", "Negotiation", 80)
    );

    private final DealPipelineStageRepository repository;
    private final Clock clock = Clock.systemUTC();

    public DealPipelineStageProvisioningService(DealPipelineStageRepository repository) { this.repository = repository; }

    @Transactional
    public void provisionDefaults(Tenant tenant) {
        if (repository.findAllByTenant_IdOrderBySortOrderAsc(tenant.getId()).size() > 0) return;
        LocalDateTime now = LocalDateTime.now(clock);
        for (int index = 0; index < DEFAULTS.size(); index++) {
            DefaultStage template = DEFAULTS.get(index);
            DealPipelineStage stage = new DealPipelineStage();
            stage.setId(UUID.randomUUID());
            stage.setTenant(tenant);
            stage.setKey(template.key());
            stage.setLabel(template.label());
            stage.setProbability(template.probability());
            stage.setSortOrder((index + 1) * 10);
            stage.setActive(true);
            stage.setCreatedAt(now);
            stage.setUpdatedAt(now);
            repository.save(stage);
        }
    }

    private record DefaultStage(String key, String label, int probability) { }
}
