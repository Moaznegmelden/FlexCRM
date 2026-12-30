/*
   Campaigns and reusable lead work cycles.
   Existing leads are preserved and receive an active Fresh Lead work cycle.
*/

CREATE TABLE dbo.crm_campaigns
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    name NVARCHAR(160) NOT NULL,
    channel NVARCHAR(80) NULL,
    objective NVARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT DF_crm_campaigns_status DEFAULT 'DRAFT',
    start_date DATE NULL,
    end_date DATE NULL,
    budget DECIMAL(19, 4) NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_campaigns_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_campaigns_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_crm_campaigns PRIMARY KEY (id),
    CONSTRAINT UQ_crm_campaigns_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT UQ_crm_campaigns_tenant_name UNIQUE (tenant_id, name),
    CONSTRAINT FK_crm_campaigns_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_campaigns_created_by FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT CK_crm_campaigns_status CHECK (status IN ('DRAFT', 'ACTIVE', 'COMPLETED', 'ARCHIVED')),
    CONSTRAINT CK_crm_campaigns_date_range CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT CK_crm_campaigns_budget CHECK (budget IS NULL OR budget >= 0)
);

CREATE INDEX IX_crm_campaigns_tenant_status ON dbo.crm_campaigns (tenant_id, status, created_at DESC);

ALTER TABLE dbo.leads
    ADD CONSTRAINT UQ_leads_tenant_id UNIQUE (tenant_id, id);

CREATE TABLE dbo.lead_work_cycles
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    lead_id UNIQUEIDENTIFIER NOT NULL,
    campaign_id UNIQUEIDENTIFIER NULL,
    lead_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT DF_lead_work_cycles_status DEFAULT 'ACTIVE',
    outcome VARCHAR(30) NULL,
    started_by_user_id UNIQUEIDENTIFIER NOT NULL,
    started_at DATETIME2(3) NOT NULL CONSTRAINT DF_lead_work_cycles_started_at DEFAULT SYSUTCDATETIME(),
    completed_by_user_id UNIQUEIDENTIFIER NULL,
    completed_at DATETIME2(3) NULL,

    CONSTRAINT PK_lead_work_cycles PRIMARY KEY (id),
    CONSTRAINT UQ_lead_work_cycles_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT FK_lead_work_cycles_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_lead_work_cycles_lead FOREIGN KEY (tenant_id, lead_id)
        REFERENCES dbo.leads (tenant_id, id),
    CONSTRAINT FK_lead_work_cycles_campaign FOREIGN KEY (tenant_id, campaign_id)
        REFERENCES dbo.crm_campaigns (tenant_id, id),
    CONSTRAINT FK_lead_work_cycles_started_by FOREIGN KEY (started_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT FK_lead_work_cycles_completed_by FOREIGN KEY (completed_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT CK_lead_work_cycles_type CHECK (lead_type IN ('FRESH', 'COLD_CALL')),
    CONSTRAINT CK_lead_work_cycles_status CHECK (status IN ('ACTIVE', 'COMPLETED')),
    CONSTRAINT CK_lead_work_cycles_completion CHECK
        ((status = 'ACTIVE' AND completed_at IS NULL AND completed_by_user_id IS NULL AND outcome IS NULL)
         OR (status = 'COMPLETED' AND completed_at IS NOT NULL AND completed_by_user_id IS NOT NULL AND outcome IS NOT NULL))
);

/* A lead can have only one active work cycle; completed history remains available. */
CREATE UNIQUE INDEX UX_lead_work_cycles_one_active
    ON dbo.lead_work_cycles (tenant_id, lead_id)
    WHERE status = 'ACTIVE';
CREATE INDEX IX_lead_work_cycles_tenant_bucket
    ON dbo.lead_work_cycles (tenant_id, lead_type, status, started_at DESC);
CREATE INDEX IX_lead_work_cycles_campaign
    ON dbo.lead_work_cycles (tenant_id, campaign_id, status);

CREATE TABLE dbo.lead_activities
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    work_cycle_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    activity_type VARCHAR(20) NOT NULL,
    result VARCHAR(30) NULL,
    feedback NVARCHAR(2000) NOT NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_lead_activities_created_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_lead_activities PRIMARY KEY (id),
    CONSTRAINT FK_lead_activities_work_cycle FOREIGN KEY (tenant_id, work_cycle_id)
        REFERENCES dbo.lead_work_cycles (tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT FK_lead_activities_created_by FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT CK_lead_activities_type CHECK (activity_type IN ('CALL', 'NOTE', 'FOLLOW_UP', 'OUTCOME'))
);

CREATE INDEX IX_lead_activities_tenant_cycle_created
    ON dbo.lead_activities (tenant_id, work_cycle_id, created_at DESC);

/* Keep current records intact and make them visible in the new Fresh Leads queue. */
INSERT INTO dbo.lead_work_cycles
    (id, tenant_id, lead_id, campaign_id, lead_type, status, outcome, started_by_user_id, started_at)
SELECT NEWID(), lead.tenant_id, lead.id, NULL, 'FRESH', 'ACTIVE', NULL,
       lead.created_by_user_id, lead.created_at
FROM dbo.leads lead;
