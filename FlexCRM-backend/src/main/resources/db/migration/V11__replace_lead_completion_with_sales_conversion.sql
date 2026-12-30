/*
   Store a lead's queue and original campaign on the lead itself. A lead stays
   active until a seller converts it to a contact. Deals keep the original
   lead/campaign attribution so a lost deal can be returned to the right queue.
*/

ALTER TABLE dbo.crm_contacts
    ADD source_campaign_id UNIQUEIDENTIFIER NULL;
GO

ALTER TABLE dbo.crm_contacts
    ADD CONSTRAINT UQ_crm_contacts_tenant_id UNIQUE (tenant_id, id);

ALTER TABLE dbo.crm_contacts
    ADD CONSTRAINT FK_crm_contacts_source_campaign FOREIGN KEY (tenant_id, source_campaign_id)
        REFERENCES dbo.crm_campaigns (tenant_id, id);
GO

ALTER TABLE dbo.leads
    ADD queue_bucket VARCHAR(30) NOT NULL
        CONSTRAINT DF_leads_queue_bucket DEFAULT 'FRESH_LEADS',
        campaign_id UNIQUEIDENTIFIER NULL,
        converted_contact_id UNIQUEIDENTIFIER NULL;
GO

ALTER TABLE dbo.leads
    ADD CONSTRAINT CK_leads_queue_bucket
        CHECK (queue_bucket IN ('FRESH_LEADS', 'COLD_CALLS', 'PREVIOUS_CAMPAIGNS', 'CONVERTED'));

ALTER TABLE dbo.leads
    ADD CONSTRAINT FK_leads_source_campaign FOREIGN KEY (tenant_id, campaign_id)
        REFERENCES dbo.crm_campaigns (tenant_id, id);

ALTER TABLE dbo.leads
    ADD CONSTRAINT FK_leads_converted_contact FOREIGN KEY (tenant_id, converted_contact_id)
        REFERENCES dbo.crm_contacts (tenant_id, id);

CREATE UNIQUE INDEX UX_leads_converted_contact
    ON dbo.leads (tenant_id, converted_contact_id)
    WHERE converted_contact_id IS NOT NULL;
GO

/* Carry forward each lead's latest source. Previous Campaigns is reserved for campaign-attributed Lost Deals. */
;WITH RankedCycles AS
(
    SELECT cycle.tenant_id, cycle.lead_id, cycle.campaign_id, cycle.lead_type, cycle.status, cycle.outcome,
           ROW_NUMBER() OVER (PARTITION BY cycle.tenant_id, cycle.lead_id
                              ORDER BY cycle.started_at DESC, cycle.id DESC) AS row_num
    FROM dbo.lead_work_cycles cycle
)
UPDATE lead
SET campaign_id = latest.campaign_id,
    queue_bucket = CASE
        WHEN latest.status = 'ACTIVE' AND latest.lead_type = 'FRESH' THEN 'FRESH_LEADS'
        WHEN latest.status = 'ACTIVE' AND latest.lead_type = 'COLD_CALL' THEN 'COLD_CALLS'
        WHEN latest.status = 'COMPLETED' AND latest.outcome = 'LOST_DEAL'
             AND latest.campaign_id IS NOT NULL THEN 'PREVIOUS_CAMPAIGNS'
        WHEN latest.status = 'COMPLETED' AND latest.outcome = 'LOST_DEAL' THEN 'COLD_CALLS'
        WHEN latest.lead_type = 'FRESH' THEN 'FRESH_LEADS'
        ELSE 'COLD_CALLS'
    END
FROM dbo.leads lead
JOIN RankedCycles latest ON latest.tenant_id = lead.tenant_id
                        AND latest.lead_id = lead.id
                        AND latest.row_num = 1;
GO

/* Legacy completed leads remain workable; their old OUTCOME activity is retained in history. */
;WITH RankedCycles AS
(
    SELECT cycle.id, cycle.tenant_id, cycle.lead_id, cycle.status,
           ROW_NUMBER() OVER (PARTITION BY cycle.tenant_id, cycle.lead_id
                              ORDER BY cycle.started_at DESC, cycle.id DESC) AS row_num
    FROM dbo.lead_work_cycles cycle
)
UPDATE cycle
SET status = 'ACTIVE', outcome = NULL, completed_by_user_id = NULL, completed_at = NULL
FROM dbo.lead_work_cycles cycle
JOIN RankedCycles latest ON latest.id = cycle.id AND latest.row_num = 1
WHERE cycle.status = 'COMPLETED'
  AND NOT EXISTS
  (
      SELECT 1 FROM dbo.lead_work_cycles active_cycle
      WHERE active_cycle.tenant_id = cycle.tenant_id
        AND active_cycle.lead_id = cycle.lead_id
        AND active_cycle.status = 'ACTIVE'
  );
GO

/* Campaign attribution is now also present on converted contacts. */
UPDATE contact
SET source_campaign_id = lead.campaign_id
FROM dbo.crm_contacts contact
JOIN dbo.leads lead ON lead.tenant_id = contact.tenant_id
                   AND lead.converted_contact_id = contact.id;
GO

CREATE TABLE dbo.crm_deals
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    contact_id UNIQUEIDENTIFIER NOT NULL,
    company_id UNIQUEIDENTIFIER NULL,
    source_lead_id UNIQUEIDENTIFIER NULL,
    campaign_id UNIQUEIDENTIFIER NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    title NVARCHAR(200) NOT NULL,
    amount DECIMAL(19, 4) NULL,
    currency CHAR(3) NOT NULL CONSTRAINT DF_crm_deals_currency DEFAULT 'EGP',
    stage VARCHAR(40) NOT NULL CONSTRAINT DF_crm_deals_stage DEFAULT 'QUALIFICATION',
    status VARCHAR(10) NOT NULL CONSTRAINT DF_crm_deals_status DEFAULT 'OPEN',
    close_reason NVARCHAR(1000) NULL,
    returned_to_leads BIT NOT NULL CONSTRAINT DF_crm_deals_returned DEFAULT 0,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_deals_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_deals_updated_at DEFAULT SYSUTCDATETIME(),
    closed_at DATETIME2(3) NULL,

    CONSTRAINT PK_crm_deals PRIMARY KEY (id),
    CONSTRAINT UQ_crm_deals_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT FK_crm_deals_tenant FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_deals_contact FOREIGN KEY (tenant_id, contact_id)
        REFERENCES dbo.crm_contacts (tenant_id, id),
    CONSTRAINT FK_crm_deals_company FOREIGN KEY (tenant_id, company_id)
        REFERENCES dbo.crm_companies (tenant_id, id),
    CONSTRAINT FK_crm_deals_source_lead FOREIGN KEY (tenant_id, source_lead_id)
        REFERENCES dbo.leads (tenant_id, id),
    CONSTRAINT FK_crm_deals_campaign FOREIGN KEY (tenant_id, campaign_id)
        REFERENCES dbo.crm_campaigns (tenant_id, id),
    CONSTRAINT FK_crm_deals_created_by FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT CK_crm_deals_amount CHECK (amount IS NULL OR amount >= 0),
    CONSTRAINT CK_crm_deals_status CHECK (status IN ('OPEN', 'WON', 'LOST')),
    CONSTRAINT CK_crm_deals_stage CHECK (stage IN ('QUALIFICATION', 'NEEDS_ANALYSIS', 'PROPOSAL', 'NEGOTIATION')),
    CONSTRAINT CK_crm_deals_closed CHECK
        ((status = 'OPEN' AND closed_at IS NULL) OR (status IN ('WON', 'LOST') AND closed_at IS NOT NULL))
);
GO

CREATE INDEX IX_crm_deals_tenant_status_stage ON dbo.crm_deals (tenant_id, status, stage, updated_at DESC);
CREATE INDEX IX_crm_deals_tenant_contact ON dbo.crm_deals (tenant_id, contact_id, created_at DESC);
CREATE INDEX IX_crm_deals_tenant_campaign ON dbo.crm_deals (tenant_id, campaign_id);
GO

CREATE TABLE dbo.crm_deal_activities
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    deal_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    activity_type VARCHAR(20) NOT NULL,
    result NVARCHAR(40) NULL,
    feedback NVARCHAR(2000) NOT NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_deal_activities_created DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_crm_deal_activities PRIMARY KEY (id),
    CONSTRAINT FK_crm_deal_activities_deal FOREIGN KEY (tenant_id, deal_id)
        REFERENCES dbo.crm_deals (tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_deal_activities_user FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id),
    CONSTRAINT CK_crm_deal_activities_type CHECK (activity_type IN ('CALL', 'EMAIL', 'MEETING', 'NOTE', 'TASK'))
);
GO

CREATE INDEX IX_crm_deal_activities_tenant_deal_created
    ON dbo.crm_deal_activities (tenant_id, deal_id, created_at DESC);
