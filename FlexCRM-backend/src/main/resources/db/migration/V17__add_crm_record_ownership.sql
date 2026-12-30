/* Record ownership and record-scope permissions for tenant CRM modules. */

ALTER TABLE dbo.users
    ADD CONSTRAINT UQ_users_tenant_id_id UNIQUE (tenant_id, id);
GO

ALTER TABLE dbo.leads ADD owner_user_id UNIQUEIDENTIFIER NULL;
ALTER TABLE dbo.crm_contacts ADD owner_user_id UNIQUEIDENTIFIER NULL;
ALTER TABLE dbo.crm_companies ADD owner_user_id UNIQUEIDENTIFIER NULL;
ALTER TABLE dbo.crm_deals ADD owner_user_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.leads SET owner_user_id = created_by_user_id;
UPDATE dbo.crm_contacts SET owner_user_id = created_by_user_id;
UPDATE dbo.crm_companies SET owner_user_id = created_by_user_id;
UPDATE dbo.crm_deals SET owner_user_id = created_by_user_id;
GO

ALTER TABLE dbo.leads ALTER COLUMN owner_user_id UNIQUEIDENTIFIER NOT NULL;
ALTER TABLE dbo.crm_contacts ALTER COLUMN owner_user_id UNIQUEIDENTIFIER NOT NULL;
ALTER TABLE dbo.crm_companies ALTER COLUMN owner_user_id UNIQUEIDENTIFIER NOT NULL;
ALTER TABLE dbo.crm_deals ALTER COLUMN owner_user_id UNIQUEIDENTIFIER NOT NULL;
GO

ALTER TABLE dbo.leads ADD CONSTRAINT FK_leads_owner FOREIGN KEY (tenant_id, owner_user_id)
    REFERENCES dbo.users (tenant_id, id);
ALTER TABLE dbo.crm_contacts ADD CONSTRAINT FK_crm_contacts_owner FOREIGN KEY (tenant_id, owner_user_id)
    REFERENCES dbo.users (tenant_id, id);
ALTER TABLE dbo.crm_companies ADD CONSTRAINT FK_crm_companies_owner FOREIGN KEY (tenant_id, owner_user_id)
    REFERENCES dbo.users (tenant_id, id);
ALTER TABLE dbo.crm_deals ADD CONSTRAINT FK_crm_deals_owner FOREIGN KEY (tenant_id, owner_user_id)
    REFERENCES dbo.users (tenant_id, id);
GO

CREATE INDEX IX_leads_tenant_owner_created ON dbo.leads (tenant_id, owner_user_id, created_at DESC);
CREATE INDEX IX_crm_contacts_tenant_owner_name ON dbo.crm_contacts (tenant_id, owner_user_id, last_name, first_name);
CREATE INDEX IX_crm_companies_tenant_owner_name ON dbo.crm_companies (tenant_id, owner_user_id, name);
CREATE INDEX IX_crm_deals_tenant_owner_status_updated ON dbo.crm_deals (tenant_id, owner_user_id, status, updated_at DESC);
GO

INSERT INTO dbo.permissions (id, permission_key, description)
VALUES
    (NEWID(), 'leads.view_all', N'View every lead in the workspace, not only owned leads.'),
    (NEWID(), 'leads.update_all', N'Edit leads owned by other employees.'),
    (NEWID(), 'leads.delete_all', N'Delete leads owned by other employees.'),
    (NEWID(), 'leads.assign', N'Assign leads to another active employee.'),
    (NEWID(), 'contacts.view_all', N'View every contact in the workspace, not only owned contacts.'),
    (NEWID(), 'contacts.update_all', N'Edit contacts owned by other employees.'),
    (NEWID(), 'contacts.delete_all', N'Delete contacts owned by other employees.'),
    (NEWID(), 'contacts.assign', N'Assign contacts to another active employee.'),
    (NEWID(), 'companies.view_all', N'View every company in the workspace, not only owned companies.'),
    (NEWID(), 'companies.update_all', N'Edit companies owned by other employees.'),
    (NEWID(), 'companies.delete_all', N'Delete companies owned by other employees.'),
    (NEWID(), 'companies.assign', N'Assign companies to another active employee.'),
    (NEWID(), 'deals.view_all', N'View every deal in the workspace, not only owned deals.'),
    (NEWID(), 'deals.update_all', N'Edit deals owned by other employees.'),
    (NEWID(), 'deals.delete_all', N'Delete deals owned by other employees.'),
    (NEWID(), 'deals.assign', N'Assign deals to another active employee.');
GO

/* ADMIN and SALES_MANAGER receive full scope over the core CRM records. */
INSERT INTO dbo.role_permissions (role_id, permission_id)
SELECT role.id, permission.id
FROM dbo.roles role
CROSS JOIN dbo.permissions permission
WHERE role.name IN ('ADMIN', 'SALES_MANAGER')
  AND permission.permission_key IN
  (
      'leads.view_all', 'leads.update_all', 'leads.delete_all', 'leads.assign',
      'contacts.view_all', 'contacts.update_all', 'contacts.delete_all', 'contacts.assign',
      'companies.view_all', 'companies.update_all', 'companies.delete_all', 'companies.assign',
      'deals.view_all', 'deals.update_all', 'deals.delete_all', 'deals.assign'
  );
GO

INSERT INTO dbo.tenant_role_permissions (tenant_role_id, permission_id)
SELECT tenant_role.id, permission.id
FROM dbo.tenant_roles tenant_role
CROSS JOIN dbo.permissions permission
WHERE tenant_role.role_key IN ('ADMIN', 'SALES_MANAGER')
  AND permission.permission_key IN
  (
      'leads.view_all', 'leads.update_all', 'leads.delete_all', 'leads.assign',
      'contacts.view_all', 'contacts.update_all', 'contacts.delete_all', 'contacts.assign',
      'companies.view_all', 'companies.update_all', 'companies.delete_all', 'companies.assign',
      'deals.view_all', 'deals.update_all', 'deals.delete_all', 'deals.assign'
  );
GO
