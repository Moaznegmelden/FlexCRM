package com.flexcrm.backend.crm.task;

import com.flexcrm.backend.crm.contact.CrmContact;
import com.flexcrm.backend.crm.deal.CrmDeal;
import com.flexcrm.backend.lead.Lead;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.user.User;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "crm_tasks", schema = "dbo", indexes = {
        @Index(name = "IX_crm_tasks_tenant_status_due", columnList = "tenant_id, status, due_date"),
        @Index(name = "IX_crm_tasks_tenant_assignee_status_due", columnList = "tenant_id, assigned_to_user_id, status, due_date")
})
public class CrmTask {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_to_user_id", nullable = false)
    private User assignedTo;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CrmTaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private CrmTaskPriority priority;

    @Column(name = "lead_id")
    private UUID leadId;

    @Column(name = "contact_id")
    private UUID contactId;

    @Column(name = "deal_id")
    private UUID dealId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(name = "tenant_id", referencedColumnName = "tenant_id", insertable = false, updatable = false),
            @JoinColumn(name = "lead_id", referencedColumnName = "id", insertable = false, updatable = false)
    })
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(name = "tenant_id", referencedColumnName = "tenant_id", insertable = false, updatable = false),
            @JoinColumn(name = "contact_id", referencedColumnName = "id", insertable = false, updatable = false)
    })
    private CrmContact contact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(name = "tenant_id", referencedColumnName = "tenant_id", insertable = false, updatable = false),
            @JoinColumn(name = "deal_id", referencedColumnName = "id", insertable = false, updatable = false)
    })
    private CrmDeal deal;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected CrmTask() { }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public User getAssignedTo() { return assignedTo; }
    public void setAssignedTo(User assignedTo) { this.assignedTo = assignedTo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public CrmTaskStatus getStatus() { return status; }
    public void setStatus(CrmTaskStatus status) { this.status = status; }
    public CrmTaskPriority getPriority() { return priority; }
    public void setPriority(CrmTaskPriority priority) { this.priority = priority; }
    public Lead getLead() { return lead; }
    public void setLead(Lead lead) {
        this.lead = lead;
        this.leadId = lead != null ? lead.getId() : null;
    }

    public CrmContact getContact() { return contact; }
    public void setContact(CrmContact contact) {
        this.contact = contact;
        this.contactId = contact != null ? contact.getId() : null;
    }

    public CrmDeal getDeal() { return deal; }
    public void setDeal(CrmDeal deal) {
        this.deal = deal;
        this.dealId = deal != null ? deal.getId() : null;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
