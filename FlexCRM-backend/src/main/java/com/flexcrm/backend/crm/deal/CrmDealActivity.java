package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "crm_deal_activities", schema = "dbo")
public class CrmDealActivity {
    @Id @Column(name = "id", nullable = false) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "tenant_id", nullable = false) private Tenant tenant;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "deal_id", nullable = false) private CrmDeal deal;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "created_by_user_id", nullable = false) private User createdBy;
    @Enumerated(EnumType.STRING) @Column(name = "activity_type", nullable = false, length = 20) private DealActivityType activityType;
    @Column(name = "result", length = 40) private String result;
    @Column(name = "feedback", nullable = false, length = 2000) private String feedback;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;

    protected CrmDealActivity() { }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public CrmDeal getDeal() { return deal; }
    public void setDeal(CrmDeal deal) { this.deal = deal; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public DealActivityType getActivityType() { return activityType; }
    public void setActivityType(DealActivityType activityType) { this.activityType = activityType; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
