/* =========================================================
   FlexCRM - V1
   Platform and Tenant Tables
   SQL Server
   ========================================================= */


/* =========================================================
   1. TENANTS
   ========================================================= */

CREATE TABLE dbo.tenants
(
    id UNIQUEIDENTIFIER NOT NULL,
    name NVARCHAR(200) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL
        CONSTRAINT DF_tenants_status DEFAULT 'PENDING',

    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenants_created_at
        DEFAULT SYSUTCDATETIME(),

    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenants_updated_at
        DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_tenants
        PRIMARY KEY (id),

    CONSTRAINT UQ_tenants_slug
        UNIQUE (slug),

    CONSTRAINT CK_tenants_status
        CHECK (status IN ('PENDING', 'ACTIVE', 'SUSPENDED', 'CLOSED')),

    CONSTRAINT CK_tenants_slug
        CHECK (
            LEN(slug) BETWEEN 3 AND 100
                AND slug NOT LIKE '%[^a-z0-9-]%'
                AND slug NOT LIKE '-%'
                AND slug NOT LIKE '%-'
            )
);


/* =========================================================
   2. TENANT SETTINGS
   ========================================================= */

CREATE TABLE dbo.tenant_settings
(
    tenant_id UNIQUEIDENTIFIER NOT NULL,

    default_language VARCHAR(10) NOT NULL
        CONSTRAINT DF_tenant_settings_language DEFAULT 'en',

    default_currency CHAR(3) NOT NULL
        CONSTRAINT DF_tenant_settings_currency DEFAULT 'USD',

    default_timezone VARCHAR(100) NOT NULL
        CONSTRAINT DF_tenant_settings_timezone DEFAULT 'UTC',

    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenant_settings_created_at
        DEFAULT SYSUTCDATETIME(),

    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenant_settings_updated_at
        DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_tenant_settings
        PRIMARY KEY (tenant_id),

    CONSTRAINT FK_tenant_settings_tenants
        FOREIGN KEY (tenant_id)
            REFERENCES dbo.tenants (id),

    CONSTRAINT CK_tenant_settings_language
        CHECK (default_language IN ('en', 'ar')),

    CONSTRAINT CK_tenant_settings_currency
        CHECK (LEN(RTRIM(default_currency)) = 3)
);


/* =========================================================
   3. TENANT DOMAINS
   ========================================================= */

CREATE TABLE dbo.tenant_domains
(
    id UNIQUEIDENTIFIER NOT NULL,

    tenant_id UNIQUEIDENTIFIER NOT NULL,

    domain VARCHAR(255) NOT NULL,

    domain_type VARCHAR(20) NOT NULL,

    is_primary BIT NOT NULL
        CONSTRAINT DF_tenant_domains_is_primary DEFAULT 0,

    verification_status VARCHAR(20) NOT NULL
        CONSTRAINT DF_tenant_domains_verification_status
        DEFAULT 'PENDING',

    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenant_domains_created_at
        DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_tenant_domains
        PRIMARY KEY (id),

    CONSTRAINT UQ_tenant_domains_domain
        UNIQUE (domain),

    CONSTRAINT FK_tenant_domains_tenants
        FOREIGN KEY (tenant_id)
            REFERENCES dbo.tenants (id),

    CONSTRAINT CK_tenant_domains_type
        CHECK (domain_type IN ('SUBDOMAIN', 'CUSTOM')),

    CONSTRAINT CK_tenant_domains_verification
        CHECK (
            verification_status IN (
                                    'PENDING',
                                    'VERIFIED',
                                    'FAILED'
                )
            )
);


/* =========================================================
   INDEXES
   ========================================================= */

CREATE UNIQUE INDEX UX_tenant_domains_one_primary
    ON dbo.tenant_domains (tenant_id)
    WHERE is_primary = 1;