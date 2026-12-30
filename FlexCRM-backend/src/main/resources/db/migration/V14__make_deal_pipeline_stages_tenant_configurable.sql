/* Tenant-configurable open sales stages. Existing deal stage values become stage records. */
DROP INDEX IX_crm_deals_tenant_status_stage ON dbo.crm_deals;
GO

ALTER TABLE dbo.crm_deals DROP CONSTRAINT CK_crm_deals_stage;
ALTER TABLE dbo.crm_deals DROP CONSTRAINT DF_crm_deals_stage;
GO

CREATE TABLE dbo.crm_deal_stages
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    stage_key VARCHAR(50) NOT NULL,
    label NVARCHAR(100) NOT NULL,
    probability INT NOT NULL,
    sort_order INT NOT NULL,
    is_active BIT NOT NULL CONSTRAINT DF_crm_deal_stages_active DEFAULT 1,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_deal_stages_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_deal_stages_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_crm_deal_stages PRIMARY KEY (id),
    CONSTRAINT UQ_crm_deal_stages_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT UQ_crm_deal_stages_tenant_key UNIQUE (tenant_id, stage_key),
    CONSTRAINT UQ_crm_deal_stages_tenant_label UNIQUE (tenant_id, label),
    CONSTRAINT FK_crm_deal_stages_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT CK_crm_deal_stages_probability CHECK (probability BETWEEN 0 AND 100),
    CONSTRAINT CK_crm_deal_stages_sort_order CHECK (sort_order >= 0)
);
GO

/* Give each existing workspace an editable version of its current four stages. */
INSERT INTO dbo.crm_deal_stages
    (id, tenant_id, stage_key, label, probability, sort_order, is_active)
SELECT NEWID(), tenant.id, defaults.stage_key, defaults.label, defaults.probability, defaults.sort_order, 1
FROM dbo.tenants tenant
CROSS JOIN (VALUES
    ('QUALIFICATION', N'Qualification', 20, 10),
    ('NEEDS_ANALYSIS', N'Needs analysis', 40, 20),
    ('PROPOSAL', N'Proposal', 60, 30),
    ('NEGOTIATION', N'Negotiation', 80, 40)
) AS defaults(stage_key, label, probability, sort_order);
GO

ALTER TABLE dbo.crm_deals ADD stage_id UNIQUEIDENTIFIER NULL;
GO

UPDATE deal
SET stage_id = stage.id
FROM dbo.crm_deals deal
JOIN dbo.crm_deal_stages stage
  ON stage.tenant_id = deal.tenant_id
 AND stage.stage_key = deal.stage;
GO

IF EXISTS (SELECT 1 FROM dbo.crm_deals WHERE stage_id IS NULL)
    THROW 51014, 'Could not map every existing deal to a tenant pipeline stage.', 1;
GO

ALTER TABLE dbo.crm_deals ALTER COLUMN stage_id UNIQUEIDENTIFIER NOT NULL;
ALTER TABLE dbo.crm_deals ADD CONSTRAINT FK_crm_deals_stage
    FOREIGN KEY (tenant_id, stage_id) REFERENCES dbo.crm_deal_stages (tenant_id, id);
GO

ALTER TABLE dbo.crm_deals DROP COLUMN stage;
EXEC sp_rename 'dbo.crm_deals.stage_id', 'stage', 'COLUMN';
GO

CREATE INDEX IX_crm_deals_tenant_status_stage
    ON dbo.crm_deals (tenant_id, status, stage, updated_at DESC);
GO
