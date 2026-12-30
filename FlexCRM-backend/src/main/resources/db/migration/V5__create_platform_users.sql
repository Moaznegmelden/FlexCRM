/* FlexCRM - V5: platform-level operator accounts, separate from tenant users. */

CREATE TABLE dbo.platform_users
(
    id UNIQUEIDENTIFIER NOT NULL,
    email VARCHAR(254) NOT NULL,
    first_name NVARCHAR(100) NOT NULL,
    last_name NVARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL
        CONSTRAINT DF_platform_users_status DEFAULT 'ACTIVE',
    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_platform_users_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_platform_users_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_platform_users PRIMARY KEY (id),
    CONSTRAINT UQ_platform_users_email UNIQUE (email),
    CONSTRAINT CK_platform_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED'))
);
