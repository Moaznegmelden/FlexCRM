package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.tenant.entity.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "crm_deal_stages", schema = "dbo", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_crm_deal_stages_tenant_id", columnNames = {"tenant_id", "id"}),
        @UniqueConstraint(name = "UQ_crm_deal_stages_tenant_key", columnNames = {"tenant_id", "stage_key"}),
        @UniqueConstraint(name = "UQ_crm_deal_stages_tenant_label", columnNames = {"tenant_id", "label"})
})
public class DealPipelineStage {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "stage_key", nullable = false, length = 50)
    private String key;

    @Column(name = "label", nullable = false, length = 100)
    private String label;

    @Column(name = "probability", nullable = false)
    private int probability;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected DealPipelineStage() { }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public int getProbability() { return probability; }
    public void setProbability(int probability) { this.probability = probability; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
