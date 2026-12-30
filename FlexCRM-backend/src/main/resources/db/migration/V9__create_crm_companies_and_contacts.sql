/* CRM customer organizations and contacts. These are records inside a tenant workspace. */
CREATE TABLE dbo.crm_companies
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    name NVARCHAR(200) NOT NULL,
    industry NVARCHAR(120) NULL,
    website NVARCHAR(300) NULL,
    email VARCHAR(254) NULL,
    phone NVARCHAR(40) NULL,
    city NVARCHAR(120) NULL,
    country NVARCHAR(120) NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_companies_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_companies_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_crm_companies PRIMARY KEY (id),
    CONSTRAINT UQ_crm_companies_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT FK_crm_companies_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_companies_created_by FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id)
);

CREATE INDEX IX_crm_companies_tenant_name ON dbo.crm_companies (tenant_id, name);

CREATE TABLE dbo.crm_contacts
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    company_id UNIQUEIDENTIFIER NULL,
    created_by_user_id UNIQUEIDENTIFIER NOT NULL,
    first_name NVARCHAR(100) NOT NULL,
    last_name NVARCHAR(100) NOT NULL,
    job_title NVARCHAR(120) NULL,
    email VARCHAR(254) NULL,
    phone NVARCHAR(40) NULL,
    source NVARCHAR(100) NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_contacts_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_crm_contacts_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_crm_contacts PRIMARY KEY (id),
    CONSTRAINT FK_crm_contacts_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_crm_contacts_company FOREIGN KEY (tenant_id, company_id)
        REFERENCES dbo.crm_companies (tenant_id, id),
    CONSTRAINT FK_crm_contacts_created_by FOREIGN KEY (created_by_user_id)
        REFERENCES dbo.users (id)
);

CREATE INDEX IX_crm_contacts_tenant_name ON dbo.crm_contacts (tenant_id, last_name, first_name);
CREATE INDEX IX_crm_contacts_tenant_company ON dbo.crm_contacts (tenant_id, company_id);
