/* Preserve which lead work cycle produced each deal. This keeps a later
   Lost deal from changing a newer re-engagement cycle for the same lead. */

ALTER TABLE dbo.crm_deals
    ADD source_work_cycle_id UNIQUEIDENTIFIER NULL;
GO

/* Existing open deals are linked to the lead's current active cycle when one exists. */
UPDATE deal
SET source_work_cycle_id = active_cycle.id
FROM dbo.crm_deals deal
CROSS APPLY
(
    SELECT TOP (1) cycle.id
    FROM dbo.lead_work_cycles cycle
    WHERE deal.status = 'OPEN'
      AND deal.source_lead_id IS NOT NULL
      AND cycle.tenant_id = deal.tenant_id
      AND cycle.lead_id = deal.source_lead_id
      AND cycle.status = 'ACTIVE'
    ORDER BY cycle.started_at DESC, cycle.id DESC
) active_cycle;
GO

ALTER TABLE dbo.crm_deals
    ADD CONSTRAINT FK_crm_deals_source_work_cycle
        FOREIGN KEY (tenant_id, source_work_cycle_id)
        REFERENCES dbo.lead_work_cycles (tenant_id, id);
GO

CREATE INDEX IX_crm_deals_tenant_source_work_cycle
    ON dbo.crm_deals (tenant_id, source_work_cycle_id)
    WHERE source_work_cycle_id IS NOT NULL;
GO
