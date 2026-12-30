/*
   FlexCRM - V7
   Allow each tenant to define role keys as well as role titles and grants.
   V1-V6 remain unchanged.
*/

IF OBJECT_ID(N'dbo.FK_tenant_roles_role_templates', N'F') IS NOT NULL
BEGIN
    ALTER TABLE dbo.tenant_roles
        DROP CONSTRAINT FK_tenant_roles_role_templates;
END;
