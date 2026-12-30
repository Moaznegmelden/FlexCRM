/*
   FlexCRM - V3
   Tenant-specific role titles and permission grants.
   V1 and V2 are already applied and remain unchanged.
*/

CREATE TABLE dbo.permissions
(
    id UNIQUEIDENTIFIER NOT NULL,
    permission_key VARCHAR(100) NOT NULL,
    description NVARCHAR(250) NOT NULL,
    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_permissions_created_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_permissions PRIMARY KEY (id),
    CONSTRAINT UQ_permissions_permission_key UNIQUE (permission_key)
);

INSERT INTO dbo.permissions (id, permission_key, description)
VALUES
    (NEWID(), 'dashboard.read', N'View the Overview page.'),
    (NEWID(), 'leads.read', N'View leads.'),
    (NEWID(), 'leads.create', N'Create leads.'),
    (NEWID(), 'leads.update', N'Update leads.'),
    (NEWID(), 'leads.delete', N'Delete leads.'),
    (NEWID(), 'contacts.read', N'View contacts.'),
    (NEWID(), 'contacts.create', N'Create contacts.'),
    (NEWID(), 'contacts.update', N'Update contacts.'),
    (NEWID(), 'contacts.delete', N'Delete contacts.'),
    (NEWID(), 'companies.read', N'View companies.'),
    (NEWID(), 'companies.create', N'Create companies.'),
    (NEWID(), 'companies.update', N'Update companies.'),
    (NEWID(), 'companies.delete', N'Delete companies.'),
    (NEWID(), 'deals.read', N'View deals.'),
    (NEWID(), 'deals.create', N'Create deals.'),
    (NEWID(), 'deals.update', N'Update deals.'),
    (NEWID(), 'deals.delete', N'Delete deals.'),
    (NEWID(), 'pipelines.read', N'View sales pipelines.'),
    (NEWID(), 'pipelines.manage', N'Manage sales pipelines.'),
    (NEWID(), 'tasks.read', N'View tasks.'),
    (NEWID(), 'tasks.create', N'Create tasks.'),
    (NEWID(), 'tasks.update', N'Update tasks.'),
    (NEWID(), 'tasks.delete', N'Delete tasks.'),
    (NEWID(), 'calendar.read', N'View the calendar.'),
    (NEWID(), 'activities.calls.read', N'View calls.'),
    (NEWID(), 'activities.calls.create', N'Log calls.'),
    (NEWID(), 'activities.calls.update', N'Update calls.'),
    (NEWID(), 'activities.calls.delete', N'Delete calls.'),
    (NEWID(), 'activities.notes.read', N'View notes.'),
    (NEWID(), 'activities.notes.create', N'Create notes.'),
    (NEWID(), 'activities.notes.update', N'Update notes.'),
    (NEWID(), 'activities.notes.delete', N'Delete notes.'),
    (NEWID(), 'custom-modules.read', N'View custom modules.'),
    (NEWID(), 'custom-modules.manage', N'Manage custom modules.'),
    (NEWID(), 'saved-views.read', N'View saved views.'),
    (NEWID(), 'saved-views.manage', N'Manage saved views.'),
    (NEWID(), 'data.import-export', N'Import and export workspace data.'),
    (NEWID(), 'campaigns.read', N'View campaigns.'),
    (NEWID(), 'campaigns.manage', N'Manage campaigns.'),
    (NEWID(), 'integrations.ads.read', N'View advertising integrations.'),
    (NEWID(), 'integrations.ads.manage', N'Manage advertising integrations.'),
    (NEWID(), 'lead-sources.read', N'View lead sources.'),
    (NEWID(), 'lead-sources.manage', N'Manage lead sources.'),
    (NEWID(), 'workflows.read', N'View workflows.'),
    (NEWID(), 'workflows.manage', N'Manage workflows.'),
    (NEWID(), 'workflows.history.read', N'View workflow history.'),
    (NEWID(), 'reports.read', N'View reports.'),
    (NEWID(), 'reports.sales.read', N'View sales reports.'),
    (NEWID(), 'reports.team.read', N'View team reports.'),
    (NEWID(), 'organization.users.read', N'View workspace users.'),
    (NEWID(), 'organization.users.manage', N'Manage workspace users.'),
    (NEWID(), 'organization.teams.read', N'View teams.'),
    (NEWID(), 'organization.teams.manage', N'Manage teams.'),
    (NEWID(), 'organization.branches.read', N'View branches.'),
    (NEWID(), 'organization.branches.manage', N'Manage branches.'),
    (NEWID(), 'organization.permissions.read', N'View titles and permissions.'),
    (NEWID(), 'organization.permissions.manage', N'Manage titles and permissions.'),
    (NEWID(), 'settings.organization.read', N'View organization settings.'),
    (NEWID(), 'settings.organization.update', N'Update organization settings.'),
    (NEWID(), 'settings.customization.read', N'View workspace customization.'),
    (NEWID(), 'settings.customization.update', N'Update workspace customization.'),
    (NEWID(), 'settings.integrations.read', N'View integrations settings.'),
    (NEWID(), 'settings.integrations.manage', N'Manage integrations settings.'),
    (NEWID(), 'settings.notifications.read', N'View notification settings.'),
    (NEWID(), 'settings.notifications.update', N'Update notification settings.'),
    (NEWID(), 'settings.security.read', N'View security settings.'),
    (NEWID(), 'settings.security.update', N'Update security settings.'),
    (NEWID(), 'settings.subscription.read', N'View subscription information.');

CREATE TABLE dbo.role_permissions
(
    role_id UNIQUEIDENTIFIER NOT NULL,
    permission_id UNIQUEIDENTIFIER NOT NULL,

    CONSTRAINT PK_role_permissions PRIMARY KEY (role_id, permission_id),
    CONSTRAINT FK_role_permissions_roles FOREIGN KEY (role_id)
        REFERENCES dbo.roles (id),
    CONSTRAINT FK_role_permissions_permissions FOREIGN KEY (permission_id)
        REFERENCES dbo.permissions (id)
);

CREATE TABLE dbo.tenant_roles
(
    id UNIQUEIDENTIFIER NOT NULL,
    tenant_id UNIQUEIDENTIFIER NOT NULL,
    role_key VARCHAR(50) NOT NULL,
    title NVARCHAR(100) NOT NULL,
    description NVARCHAR(250) NULL,
    is_default BIT NOT NULL
        CONSTRAINT DF_tenant_roles_is_default DEFAULT 0,
    created_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenant_roles_created_at DEFAULT SYSUTCDATETIME(),
    updated_at DATETIME2(3) NOT NULL
        CONSTRAINT DF_tenant_roles_updated_at DEFAULT SYSUTCDATETIME(),

    CONSTRAINT PK_tenant_roles PRIMARY KEY (id),
    CONSTRAINT FK_tenant_roles_tenants FOREIGN KEY (tenant_id)
        REFERENCES dbo.tenants (id) ON DELETE CASCADE,
    CONSTRAINT FK_tenant_roles_role_templates FOREIGN KEY (role_key)
        REFERENCES dbo.roles (name),
    CONSTRAINT UQ_tenant_roles_tenant_key UNIQUE (tenant_id, role_key),
    CONSTRAINT UQ_tenant_roles_tenant_title UNIQUE (tenant_id, title)
);

CREATE TABLE dbo.tenant_role_permissions
(
    tenant_role_id UNIQUEIDENTIFIER NOT NULL,
    permission_id UNIQUEIDENTIFIER NOT NULL,

    CONSTRAINT PK_tenant_role_permissions
        PRIMARY KEY (tenant_role_id, permission_id),
    CONSTRAINT FK_tenant_role_permissions_tenant_roles
        FOREIGN KEY (tenant_role_id) REFERENCES dbo.tenant_roles (id)
            ON DELETE CASCADE,
    CONSTRAINT FK_tenant_role_permissions_permissions
        FOREIGN KEY (permission_id) REFERENCES dbo.permissions (id)
);

CREATE TABLE dbo.user_tenant_roles
(
    user_id UNIQUEIDENTIFIER NOT NULL,
    tenant_role_id UNIQUEIDENTIFIER NOT NULL,

    CONSTRAINT PK_user_tenant_roles PRIMARY KEY (user_id, tenant_role_id),
    CONSTRAINT FK_user_tenant_roles_users FOREIGN KEY (user_id)
        REFERENCES dbo.users (id) ON DELETE CASCADE,
    CONSTRAINT FK_user_tenant_roles_tenant_roles
        FOREIGN KEY (tenant_role_id) REFERENCES dbo.tenant_roles (id)
            ON DELETE CASCADE
);

CREATE INDEX IX_tenant_roles_tenant_id ON dbo.tenant_roles (tenant_id);
CREATE INDEX IX_user_tenant_roles_tenant_role_id
    ON dbo.user_tenant_roles (tenant_role_id);

/* Assign the global default permission templates. */
INSERT INTO dbo.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM dbo.roles r
CROSS JOIN dbo.permissions p
WHERE r.name = 'ADMIN';

INSERT INTO dbo.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM dbo.roles r
JOIN dbo.permissions p ON p.permission_key IN
(
    'dashboard.read',
    'leads.read', 'leads.create', 'leads.update', 'leads.delete',
    'contacts.read', 'contacts.create', 'contacts.update', 'contacts.delete',
    'companies.read', 'companies.create', 'companies.update', 'companies.delete',
    'deals.read', 'deals.create', 'deals.update', 'deals.delete',
    'pipelines.read', 'pipelines.manage',
    'tasks.read', 'tasks.create', 'tasks.update', 'tasks.delete',
    'calendar.read',
    'activities.calls.read', 'activities.calls.create',
    'activities.calls.update', 'activities.calls.delete',
    'activities.notes.read', 'activities.notes.create',
    'activities.notes.update', 'activities.notes.delete',
    'custom-modules.read', 'saved-views.read', 'saved-views.manage',
    'lead-sources.read', 'workflows.read', 'workflows.history.read',
    'reports.read', 'reports.sales.read', 'reports.team.read',
    'organization.users.read', 'organization.teams.read',
    'organization.branches.read'
)
WHERE r.name = 'SALES_MANAGER';

INSERT INTO dbo.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM dbo.roles r
JOIN dbo.permissions p ON p.permission_key IN
(
    'dashboard.read',
    'leads.read', 'leads.create', 'leads.update',
    'contacts.read', 'contacts.create', 'contacts.update',
    'companies.read', 'companies.create', 'companies.update',
    'deals.read', 'deals.create', 'deals.update',
    'pipelines.read',
    'tasks.read', 'tasks.create', 'tasks.update',
    'calendar.read',
    'activities.calls.read', 'activities.calls.create', 'activities.calls.update',
    'activities.notes.read', 'activities.notes.create', 'activities.notes.update',
    'saved-views.read'
)
WHERE r.name = 'SALES_REP';

/* Create editable role titles and permission grants for existing tenants. */
INSERT INTO dbo.tenant_roles
    (id, tenant_id, role_key, title, description, is_default)
SELECT NEWID(), t.id, r.name,
       CASE r.name
           WHEN 'ADMIN' THEN N'Administrator'
           WHEN 'SALES_MANAGER' THEN N'Sales Manager'
           WHEN 'SALES_REP' THEN N'Sales Representative'
           ELSE r.name
       END,
       r.description, 1
FROM dbo.tenants t
CROSS JOIN dbo.roles r;

INSERT INTO dbo.tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, rp.permission_id
FROM dbo.tenant_roles tr
JOIN dbo.role_permissions rp ON rp.role_id =
    (SELECT r.id FROM dbo.roles r WHERE r.name = tr.role_key);

/* Preserve existing users' assigned default roles in the tenant-scoped model. */
INSERT INTO dbo.user_tenant_roles (user_id, tenant_role_id)
SELECT ur.user_id, tr.id
FROM dbo.user_roles ur
JOIN dbo.users u ON u.id = ur.user_id
JOIN dbo.roles r ON r.id = ur.role_id
JOIN dbo.tenant_roles tr
    ON tr.tenant_id = u.tenant_id AND tr.role_key = r.name;
