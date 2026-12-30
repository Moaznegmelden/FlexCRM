
/* =========================================================
   FlexCRM - V2
   Users and Roles
   SQL Server
   ========================================================= */


/* =========================================================
   1. USERS
   ========================================================= */

CREATE TABLE dbo.users
(
    id UNIQUEIDENTIFIER NOT NULL,

    tenant_id UNIQUEIDENTIFIER NOT NULL,

    first_name NVARCHAR(100) NOT NULL,

    last_name NVARCHAR(100) NOT NULL,

    email VARCHAR(254) NOT NULL,

    password_hash VARCHAR(255) NOT NULL,

    status VARCHAR(20) NOT NULL
        CONSTRAINT DF_users_status DEFAULT 'ACTIVE',

    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_users_created_at
        DEFAULT SYSUTCDATETIME(),

    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_users_updated_at
        DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_users
        PRIMARY KEY (id),

    CONSTRAINT FK_users_tenants
        FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id),

    CONSTRAINT CK_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED'))
);


/* =========================================================
   2. UNIQUE EMAIL PER TENANT
   ========================================================= */

CREATE UNIQUE INDEX UX_users_tenant_email
    ON dbo.users (tenant_id, email);


/* =========================================================
   3. ROLES
   ========================================================= */

CREATE TABLE dbo.roles
(
    id UNIQUEIDENTIFIER NOT NULL,

    name VARCHAR(50) NOT NULL,

    description NVARCHAR(250) NULL,

    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_roles_created_at
        DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_roles
        PRIMARY KEY (id),

    CONSTRAINT UQ_roles_name
        UNIQUE (name)
);


/* =========================================================
   4. USER ROLES
   ========================================================= */

CREATE TABLE dbo.user_roles
(
    user_id UNIQUEIDENTIFIER NOT NULL,

    role_id UNIQUEIDENTIFIER NOT NULL,

    CONSTRAINT PK_user_roles
        PRIMARY KEY (user_id, role_id),

    CONSTRAINT FK_user_roles_users
        FOREIGN KEY (user_id)
        REFERENCES dbo.users (id),

    CONSTRAINT FK_user_roles_roles
        FOREIGN KEY (role_id)
        REFERENCES dbo.roles (id)
);


/* =========================================================
   5. INDEXES
   ========================================================= */

CREATE INDEX IX_users_tenant_id
    ON dbo.users (tenant_id);

CREATE INDEX IX_user_roles_role_id
    ON dbo.user_roles (role_id);


/* =========================================================
   6. INITIAL SYSTEM ROLES
   ========================================================= */

INSERT INTO dbo.roles (id, name, description)
VALUES
    (NEWID(), 'ADMIN', 'Administrator permissions'),
    (NEWID(), 'SALES_MANAGER', 'Sales team management'),
    (NEWID(), 'SALES_REP', 'Sales representative permissions');

