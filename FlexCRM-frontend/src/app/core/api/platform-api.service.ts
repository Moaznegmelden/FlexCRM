import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export type PlatformPermissionKey =
  | 'platform.companies.manage'
  | 'platform.modules.manage'
  | 'platform.users.manage'
  | 'platform.tenant-users.manage';

export interface PlatformPermissionOption {
  key: PlatformPermissionKey;
  label: string;
  description: string;
}

export const PLATFORM_PERMISSION_OPTIONS: PlatformPermissionOption[] = [
  {
    key: 'platform.companies.manage',
    label: 'Company workspaces',
    description: 'Create and manage customer workspaces.'
  },
  {
    key: 'platform.modules.manage',
    label: 'Module configuration',
    description: 'Configure enabled modules for customer workspaces.'
  },
  {
    key: 'platform.users.manage',
    label: 'Platform accounts',
    description: 'View and create internal Platform Staff accounts.'
  },
  {
    key: 'platform.tenant-users.manage',
    label: 'Customer user support',
    description: 'Create employee accounts for customer workspaces.'
  }
];

export interface PlatformUserAccount {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  status: string;
  owner: boolean;
  permissions: PlatformPermissionKey[];
  createdAt: string;
}

export interface PlatformTenant {
  id: string;
  name: string;
  slug: string;
  status: string;
}

export type PlatformTenantStatus = 'PENDING' | 'ACTIVE' | 'SUSPENDED' | 'CLOSED';

export interface PlatformTenantRole {
  roleKey: string;
  title: string;
}

export interface CreatePlatformUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  permissions: PlatformPermissionKey[];
}

export interface CreateTenantEmployeeRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  roleKey: string;
}

export interface CreatedTenantEmployee {
  id: string;
  tenantId: string;
  firstName: string;
  lastName: string;
  email: string;
  status: string;
  createdAt: string;
}

export interface TenantEmployeeAccount {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  status: string;
  roleKeys: string[];
  roleTitles: string[];
  createdAt: string;
}

export interface TenantRoleAccount {
  id: string;
  roleKey: string;
  title: string;
  description: string | null;
  defaultRole: boolean;
  permissionKeys: string[];
}

export interface TenantPermissionOption {
  key: string;
  description: string;
}

export interface SaveTenantRoleRequest {
  roleKey: string;
  title: string;
  description: string;
  permissionKeys: string[];
}

export interface RegisterWorkspaceUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  roleKey: string;
}

@Injectable({ providedIn: 'root' })
export class PlatformApiService {
  private readonly http = inject(HttpClient);

  listPlatformUsers(): Observable<PlatformUserAccount[]> {
    return this.http.get<PlatformUserAccount[]>('/api/platform/users');
  }

  createPlatformUser(request: CreatePlatformUserRequest): Observable<PlatformUserAccount> {
    return this.withCsrf(() =>
      this.http.post<PlatformUserAccount>('/api/platform/users', request)
    );
  }

  listTenants(): Observable<PlatformTenant[]> {
    return this.http.get<PlatformTenant[]>('/api/platform/tenants');
  }

  updateTenantStatus(tenantId: string, status: PlatformTenantStatus): Observable<PlatformTenant> {
    return this.withCsrf(() => this.http.put<PlatformTenant>(
      `/api/platform/tenants/${encodeURIComponent(tenantId)}/status`, { status }
    ));
  }

  listTenantRoles(tenantId: string): Observable<PlatformTenantRole[]> {
    return this.http.get<PlatformTenantRole[]>(
      `/api/platform/tenants/${encodeURIComponent(tenantId)}/roles`
    );
  }

  createTenantEmployee(
    tenantId: string,
    request: CreateTenantEmployeeRequest
  ): Observable<CreatedTenantEmployee> {
    return this.withCsrf(() =>
      this.http.post<CreatedTenantEmployee>(
        `/api/platform/tenants/${encodeURIComponent(tenantId)}/users`,
        request
      )
    );
  }

  listTenantEmployees(): Observable<TenantEmployeeAccount[]> {
    return this.http.get<TenantEmployeeAccount[]>('/api/users');
  }

  registerWorkspaceUser(request: RegisterWorkspaceUserRequest): Observable<CreatedTenantEmployee> {
    return this.withCsrf(() =>
      this.http.post<CreatedTenantEmployee>('/api/users/register', request)
    );
  }

  listWorkspaceRoles(): Observable<TenantRoleAccount[]> {
    return this.http.get<TenantRoleAccount[]>('/api/tenant/roles');
  }

  listWorkspacePermissions(): Observable<TenantPermissionOption[]> {
    return this.http.get<TenantPermissionOption[]>('/api/tenant/permissions');
  }

  createWorkspaceRole(request: SaveTenantRoleRequest): Observable<TenantRoleAccount> {
    return this.withCsrf(() => this.http.post<TenantRoleAccount>('/api/tenant/roles', request));
  }

  updateWorkspaceRole(roleKey: string, request: SaveTenantRoleRequest): Observable<TenantRoleAccount> {
    return this.withCsrf(() => this.http.put<TenantRoleAccount>(
      `/api/tenant/roles/${encodeURIComponent(roleKey)}`,
      request
    ));
  }

  private withCsrf<T>(request: () => Observable<T>): Observable<T> {
    return this.http.get('/api/auth/csrf').pipe(
      map(() => undefined),
      switchMap(request)
    );
  }
}
