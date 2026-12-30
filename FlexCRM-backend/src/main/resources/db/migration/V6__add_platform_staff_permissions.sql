/* FlexCRM - V6: distinguish the Platform Owner from Platform Staff. */

ALTER TABLE dbo.platform_users
    ADD is_owner BIT NOT NULL
        CONSTRAINT DF_platform_users_is_owner DEFAULT 0;

CREATE TABLE dbo.platform_permissions
(
    permission_key VARCHAR(100) NOT NULL,
    description NVARCHAR(250) NOT NULL,

    CONSTRAINT PK_platform_permissions PRIMARY KEY (permission_key)
);

INSERT INTO dbo.platform_permissions (permission_key, description)
VALUES
    ('platform.companies.manage', N'Create and manage company workspaces.'),
    ('platform.modules.manage', N'Configure enabled modules for workspaces.'),
    ('platform.users.manage', N'Manage internal FlexCRM Platform Staff accounts.'),
    ('platform.tenant-users.manage', N'Create and manage users inside customer workspaces.');

CREATE TABLE dbo.platform_user_permissions
(
    platform_user_id UNIQUEIDENTIFIER NOT NULL,
    permission_key VARCHAR(100) NOT NULL,

    CONSTRAINT PK_platform_user_permissions
        PRIMARY KEY (platform_user_id, permission_key),
    CONSTRAINT FK_platform_user_permissions_users
        FOREIGN KEY (platform_user_id) REFERENCES dbo.platform_users (id)
            ON DELETE CASCADE,
    CONSTRAINT FK_platform_user_permissions_permissions
        FOREIGN KEY (permission_key) REFERENCES dbo.platform_permissions (permission_key)
);

/* Preserve the first existing Platform account as the initial Owner. */
EXEC sys.sp_executesql N'
;WITH ranked_platform_users AS
(
    SELECT id, ROW_NUMBER() OVER (ORDER BY created_at, id) AS rn
    FROM dbo.platform_users
    WHERE status = ''ACTIVE''
)
UPDATE platform_user
SET is_owner = 1
FROM dbo.platform_users platform_user
JOIN ranked_platform_users ranked ON ranked.id = platform_user.id
WHERE ranked.rn = 1;
';

EXEC sys.sp_executesql N'
INSERT INTO dbo.platform_user_permissions (platform_user_id, permission_key)
SELECT platform_user.id, permission.permission_key
FROM dbo.platform_users platform_user
CROSS JOIN dbo.platform_permissions permission
WHERE platform_user.is_owner = 1;
';

EXEC sys.sp_executesql N'
CREATE UNIQUE INDEX UX_platform_users_single_owner
    ON dbo.platform_users (is_owner)
    WHERE is_owner = 1;
';
