package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.crm.deal.dto.CreateDealPipelineStageRequest;
import com.flexcrm.backend.crm.deal.dto.DealPipelineStageResponse;
import com.flexcrm.backend.crm.deal.dto.ReorderDealPipelineStagesRequest;
import com.flexcrm.backend.crm.deal.dto.UpdateDealPipelineStageRequest;
import com.flexcrm.backend.crm.deal.dto.UpdateDealPipelineStageStatusRequest;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class DealPipelineStageService {
    private final DealPipelineStageRepository stageRepository;
    private final CrmDealRepository dealRepository;
    private final TenantRepository tenantRepository;
    private final Clock clock = Clock.systemUTC();

    public DealPipelineStageService(DealPipelineStageRepository stageRepository, CrmDealRepository dealRepository,
                                    TenantRepository tenantRepository) {
        this.stageRepository = stageRepository;
        this.dealRepository = dealRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<DealPipelineStageResponse> list(FlexCrmPrincipal principal) {
        requireAny(principal, "deals.read", "pipelines.read", "pipelines.manage");
        return stageRepository.findAllByTenant_IdOrderBySortOrderAsc(principal.tenantId()).stream()
                .map(DealPipelineStageResponse::from).toList();
    }

    @Transactional
    public DealPipelineStageResponse create(FlexCrmPrincipal principal, CreateDealPipelineStageRequest request) {
        require(principal, "pipelines.manage");
        String label = request.label().trim();
        ensureUniqueLabel(principal.tenantId(), label, null);
        LocalDateTime now = LocalDateTime.now(clock);
        DealPipelineStage stage = new DealPipelineStage();
        stage.setId(UUID.randomUUID());
        stage.setTenant(tenantRepository.getReferenceById(principal.tenantId()));
        stage.setKey("CUSTOM_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase());
        stage.setLabel(label);
        stage.setProbability(request.probability());
        stage.setSortOrder((int) stageRepository.findAllByTenant_IdOrderBySortOrderAsc(principal.tenantId()).stream()
                .mapToInt(DealPipelineStage::getSortOrder).max().orElse(0) + 10);
        stage.setActive(true);
        stage.setCreatedAt(now);
        stage.setUpdatedAt(now);
        return DealPipelineStageResponse.from(stageRepository.save(stage));
    }

    @Transactional
    public DealPipelineStageResponse update(FlexCrmPrincipal principal, UUID id, UpdateDealPipelineStageRequest request) {
        require(principal, "pipelines.manage");
        DealPipelineStage stage = find(principal.tenantId(), id);
        String label = request.label().trim();
        ensureUniqueLabel(principal.tenantId(), label, id);
        stage.setLabel(label);
        stage.setProbability(request.probability());
        stage.setUpdatedAt(LocalDateTime.now(clock));
        return DealPipelineStageResponse.from(stageRepository.save(stage));
    }

    @Transactional
    public List<DealPipelineStageResponse> reorder(FlexCrmPrincipal principal, ReorderDealPipelineStagesRequest request) {
        require(principal, "pipelines.manage");
        List<DealPipelineStage> active = stageRepository.findAllByTenant_IdAndActiveTrueOrderBySortOrderAsc(principal.tenantId());
        List<UUID> requested = request.stageIds();
        if (new HashSet<>(requested).size() != requested.size()
                || requested.size() != active.size()
                || !new HashSet<>(requested).equals(active.stream().map(DealPipelineStage::getId).collect(java.util.stream.Collectors.toSet()))) {
            throw new IllegalArgumentException("Choose every active stage exactly once when saving the pipeline order.");
        }
        var byId = active.stream().collect(java.util.stream.Collectors.toMap(DealPipelineStage::getId, stage -> stage));
        LocalDateTime now = LocalDateTime.now(clock);
        for (int index = 0; index < requested.size(); index++) {
            DealPipelineStage stage = byId.get(requested.get(index));
            stage.setSortOrder((index + 1) * 10);
            stage.setUpdatedAt(now);
        }
        return stageRepository.saveAll(active).stream().sorted(java.util.Comparator.comparingInt(DealPipelineStage::getSortOrder))
                .map(DealPipelineStageResponse::from).toList();
    }

    @Transactional
    public DealPipelineStageResponse setActive(FlexCrmPrincipal principal, UUID id, UpdateDealPipelineStageStatusRequest request) {
        require(principal, "pipelines.manage");
        DealPipelineStage stage = find(principal.tenantId(), id);
        if (stage.isActive() == request.active()) return DealPipelineStageResponse.from(stage);
        if (!request.active()) {
            if (stageRepository.countByTenant_IdAndActiveTrue(principal.tenantId()) <= 1) {
                throw new IllegalArgumentException("A pipeline must keep at least one active stage.");
            }
            if (dealRepository.existsByTenant_IdAndStage_IdAndStatus(principal.tenantId(), id, DealStatus.OPEN)) {
                throw new IllegalArgumentException("Move the open deals in this stage before deactivating it.");
            }
        }
        stage.setActive(request.active());
        stage.setUpdatedAt(LocalDateTime.now(clock));
        return DealPipelineStageResponse.from(stageRepository.save(stage));
    }

    private DealPipelineStage find(UUID tenantId, UUID id) {
        return stageRepository.findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pipeline stage was not found."));
    }

    private void ensureUniqueLabel(UUID tenantId, String label, UUID exceptId) {
        boolean duplicate = stageRepository.findAllByTenant_IdOrderBySortOrderAsc(tenantId).stream()
                .anyMatch(existing -> !existing.getId().equals(exceptId) && existing.getLabel().equalsIgnoreCase(label));
        if (duplicate) throw new IllegalArgumentException("A pipeline stage with this name already exists.");
    }

    private void require(FlexCrmPrincipal principal, String permission) {
        if (!principal.permissions().contains(permission)) throw new AccessDeniedException("Your role cannot manage the sales pipeline.");
    }

    private void requireAny(FlexCrmPrincipal principal, String... permissions) {
        for (String permission : permissions) {
            if (principal.permissions().contains(permission)) return;
        }
        throw new AccessDeniedException("Your role cannot view the sales pipeline.");
    }
}
