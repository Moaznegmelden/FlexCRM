/* Scheduled CRM work with tenant-safe owners and optional linked business records. */

CREATE UNIQUE INDEX UQ_users_tenant_id
    ON dbo.users (tenant_id, id);
GO

CREATE TABLE dbo.crm_tasks
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    assigned_to_user_id UNIQUEIDENTIFIER NOT NULL,
    title NVARCHAR(200) NOT NULL,
    description NVARCHAR(2000) NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT DF_crm_tasks_status DEFAULT 'OPEN',
    priority VARCHAR(20) NOT NULL CONSTRAINT DF_crm_tasks_priority DEFAULT 'NORMAL',
    lead_id UNIQUEIDENTIFIER NULL,
    contact_id UNIQUEIDENTIFIER NULL,
    deal_id UNIQUEIDENTIFIER NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_tasks_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_tasks_updated_at DEFAULT SYSUTCDATETIME(),
    completed_at DATETIME2(3) NULL,

    CONSTRAINT PK_crm_tasks PRIMARY KEY (id),
    CONSTRAINT UQ_crm_tasks_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT FK_crm_tasks_tenant FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_tasks_created_by FOREIGN KEY (tenant_id, created_by_user_id)
        REFERENCES dbo.users (tenant_id, id),
    CONSTRAINT FK_crm_tasks_assigned_to FOREIGN KEY (tenant_id, assigned_to_user_id)
        REFERENCES dbo.users (tenant_id, id),
    CONSTRAINT FK_crm_tasks_lead FOREIGN KEY (tenant_id, lead_id)
        REFERENCES dbo.leads (tenant_id, id),
    CONSTRAINT FK_crm_tasks_contact FOREIGN KEY (tenant_id, contact_id)
        REFERENCES dbo.crm_contacts (tenant_id, id),
    CONSTRAINT FK_crm_tasks_deal FOREIGN KEY (tenant_id, deal_id)
        REFERENCES dbo.crm_deals (tenant_id, id),
    CONSTRAINT CK_crm_tasks_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT CK_crm_tasks_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH')),
    CONSTRAINT CK_crm_tasks_single_target CHECK
    (
        (lead_id IS NULL AND contact_id IS NULL AND deal_id IS NULL)
        OR (lead_id IS NOT NULL AND contact_id IS NULL AND deal_id IS NULL)
        OR (lead_id IS NULL AND contact_id IS NOT NULL AND deal_id IS NULL)
        OR (lead_id IS NULL AND contact_id IS NULL AND deal_id IS NOT NULL)
    ),
    CONSTRAINT CK_crm_tasks_completion CHECK
    (
        (status = 'COMPLETED' AND completed_at IS NOT NULL)
        OR (status <> 'COMPLETED' AND completed_at IS NULL)
    )
);
GO

CREATE INDEX IX_crm_tasks_tenant_status_due
    ON dbo.crm_tasks (tenant_id, status, due_date);
CREATE INDEX IX_crm_tasks_tenant_assignee_status_due
    ON dbo.crm_tasks (tenant_id, assigned_to_user_id, status, due_date);
CREATE INDEX IX_crm_tasks_tenant_lead
    ON dbo.crm_tasks (tenant_id, lead_id) WHERE lead_id IS NOT NULL;
CREATE INDEX IX_crm_tasks_tenant_contact
    ON dbo.crm_tasks (tenant_id, contact_id) WHERE contact_id IS NOT NULL;
CREATE INDEX IX_crm_tasks_tenant_deal
    ON dbo.crm_tasks (tenant_id, deal_id) WHERE deal_id IS NOT NULL;
GO
