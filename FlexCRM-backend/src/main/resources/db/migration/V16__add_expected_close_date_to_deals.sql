ALTER TABLE dbo.crm_deals
    ADD expected_close_date DATE NULL;
GO

CREATE INDEX IX_crm_deals_tenant_status_expected_close
    ON dbo.crm_deals (tenant_id, status, expected_close_date);
GO
