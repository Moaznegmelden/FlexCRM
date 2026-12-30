/*
   FlexCRM - V8
   Keep the global and tenant-scoped Administrator roles fully privileged.
   This also repairs Administrator roles provisioned before this migration.
*/

INSERT INTO dbo.role_permissions (role_id, permission_id)
SELECT admin_role.id, permission.id
FROM dbo.roles admin_role
CROSS JOIN dbo.permissions permission
WHERE admin_role.name = 'ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM dbo.role_permissions existing
      WHERE existing.role_id = admin_role.id
        AND existing.permission_id = permission.id
  );

INSERT INTO dbo.tenant_role_permissions (tenant_role_id, permission_id)
SELECT tenant_admin.id, permission.id
FROM dbo.tenant_roles tenant_admin
CROSS JOIN dbo.permissions permission
WHERE tenant_admin.role_key = 'ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM dbo.tenant_role_permissions existing
      WHERE existing.tenant_role_id = tenant_admin.id
        AND existing.permission_id = permission.id
  );
