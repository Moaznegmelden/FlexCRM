package com.flexcrm.backend.crm.deal;

import com.flexcrm.backend.campaign.CrmCampaign;
import com.flexcrm.backend.crm.company.CrmCompany;
import com.flexcrm.backend.crm.contact.CrmContact;
import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "crm_deals", schema = "dbo")
public class CrmDeal {
    @Id @Column(name = "id", nullable = false)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "contact_id", nullable = false)
    private CrmContact contact;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id")
    private CrmCompany company;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "source_lead_id")
    private Lead sourceLead;
    @Column(name = "source_work_cycle_id")
    private UUID sourceWorkCycleId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "campaign_id")
    private CrmCampaign campaign;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;
    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "amount", precision = 19, scale = 4)
    private BigDecimal amount;
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;
    @Column(name = "expected_close_date")
    private LocalDate expectedCloseDate;
    @Column(name = "stage", nullable = false)
    private UUID stageId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "tenant_id",
                    referencedColumnName = "tenant_id",
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "stage",
                    referencedColumnName = "id",
                    insertable = false,
                    updatable = false
            )
    })
    private DealPipelineStage stage;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 10)
    private DealStatus status;
    @Column(name = "close_reason", length = 1000)
    private String closeReason;
    @Column(name = "returned_to_leads", nullable = false)
    private boolean returnedToLeads;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    protected CrmDeal() { }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public CrmContact getContact() { return contact; }
    public void setContact(CrmContact contact) { this.contact = contact; }
    public CrmCompany getCompany() { return company; }
    public void setCompany(CrmCompany company) { this.company = company; }
    public Lead getSourceLead() { return sourceLead; }
    public void setSourceLead(Lead sourceLead) { this.sourceLead = sourceLead; }
    public UUID getSourceWorkCycleId() { return sourceWorkCycleId; }
    public void setSourceWorkCycleId(UUID sourceWorkCycleId) { this.sourceWorkCycleId = sourceWorkCycleId; }
    public CrmCampaign getCampaign() { return campaign; }
    public void setCampaign(CrmCampaign campaign) { this.campaign = campaign; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getExpectedCloseDate() { return expectedCloseDate; }
    public void setExpectedCloseDate(LocalDate expectedCloseDate) { this.expectedCloseDate = expectedCloseDate; }
    public UUID getStageId() {
        return stageId;
    }

    public DealPipelineStage getStage() {
        return stage;
    }

    public void setStage(DealPipelineStage stage) {
        this.stage = stage;
        this.stageId = stage != null ? stage.getId() : null;
    }
    public DealStatus getStatus() { return status; }
    public void setStatus(DealStatus status) { this.status = status; }
    public String getCloseReason() { return closeReason; }
    public void setCloseReason(String closeReason) { this.closeReason = closeReason; }
    public boolean isReturnedToLeads() { return returnedToLeads; }
    public void setReturnedToLeads(boolean returnedToLeads) { this.returnedToLeads = returnedToLeads; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
