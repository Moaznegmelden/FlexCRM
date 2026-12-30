/*
   FlexCRM - V4
   First tenant-owned CRM record: leads.
*/

CREATE TABLE dbo.leads
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    first_name NVARCHAR(100) NOT NULL,
    last_name NVARCHAR(100) NOT NULL,
    email VARCHAR(254) NULL,
    company_name NVARCHAR(200) NULL,
    phone NVARCHAR(40) NULL,
    source NVARCHAR(100) NULL,
    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_leads_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_leads_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_leads PRIMARY KEY (id),
    CONSTRAINT FK_leads_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_leads_created_by_users FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id)
);

CREATE INDEX IX_leads_tenant_created_at
    ON dbo.leads (tenant_id, created_at DESC);

CREATE INDEX IX_leads_tenant_email
    ON dbo.leads (tenant_id, email)
    WHERE email IS NOT NULL;
