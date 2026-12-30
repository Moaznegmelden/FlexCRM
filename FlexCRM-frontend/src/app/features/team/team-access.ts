import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { finalize } from 'rxjs';
import { Router } from '@angular/router';
import {
  PlatformApiService,
  SaveTenantRoleRequest,
  TenantEmployeeAccount,
  TenantPermissionOption,
  TenantRoleAccount
} from '../../core/api/platform-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

interface RegisterWorkspaceUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  roleKey: string;
}

interface PermissionGroup {
  key: string;
  label: string;
  permissions: TenantPermissionOption[];
}

@Component({
  selector: 'app-team-access',
  imports: [FormsModule, DatePipe],
  templateUrl: './team-access.html'
})
export class TeamAccessPageComponent {
  private readonly currentUser = inject(CurrentUserService);
  private readonly api = inject(PlatformApiService);
  private readonly router = inject(Router);
  private loaded = false;

  readonly user = this.currentUser.user;
  readonly sessionStatus = this.currentUser.status;
  readonly activeTab = signal<'employees' | 'roles'>('employees');
  readonly employees = signal<TenantEmployeeAccount[]>([]);
  readonly roles = signal<TenantRoleAccount[]>([]);
  readonly permissions = signal<TenantPermissionOption[]>([]);
  readonly loading = signal(false);
  readonly savingEmployee = signal(false);
  readonly savingRole = signal(false);
  readonly errorMessage = signal('');
  readonly employeeSuccess = signal('');
  readonly roleSuccess = signal('');
  readonly selectedRoleKey = signal('');
  readonly isNewRole = signal(false);

  readonly canReadEmployees = computed(() =>
    this.user()?.permissions.includes('organization.users.read') ?? false
  );
  readonly canManageEmployees = computed(() =>
    this.user()?.permissions.includes('organization.users.manage') ?? false
  );
  readonly canReadRoles = computed(() =>
    this.user()?.permissions.includes('organization.permissions.read') ?? false
  );
  readonly canManageRoles = computed(() =>
    this.user()?.permissions.includes('organization.permissions.manage') ?? false
  );
  readonly selectedRole = computed(() =>
    this.roles().find((role) => role.roleKey === this.selectedRoleKey()) ?? null
  );
  readonly canEditSelectedRole = computed(() =>
    this.canManageRoles() && !!this.selectedRole() && this.selectedRole()?.roleKey !== 'ADMIN'
  );
  readonly permissionGroups = computed<PermissionGroup[]>(() => {
    const groups = new Map<string, TenantPermissionOption[]>();
    for (const permission of this.permissions()) {
      const parts = permission.key.split('.');
      const groupKey = ['activities', 'integrations'].includes(parts[0])
        ? parts.slice(0, 2).join('.')
        : parts[0];
      groups.set(groupKey, [...(groups.get(groupKey) ?? []), permission]);
    }
    return [...groups.entries()]
      .sort(([left], [right]) => left.localeCompare(right))
      .map(([key, values]) => ({ key, label: humanize(key), permissions: values }));
  });

  employeeForm: RegisterWorkspaceUserRequest = {
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    roleKey: ''
  };

  roleForm: SaveTenantRoleRequest = {
    roleKey: '',
    title: '',
    description: '',
    permissionKeys: []
  };

  constructor() {
    this.currentUser.load();
    effect(() => {
      if (this.sessionStatus() === 'anonymous') {
        this.router.navigateByUrl('/login');
        return;
      }
      if (this.sessionStatus() === 'authenticated' && !this.loaded) {
        this.loaded = true;
        this.loadWorkspaceAccess();
      }
    });
  }

  selectTab(tab: 'employees' | 'roles'): void {
    this.activeTab.set(tab);
    this.errorMessage.set('');
  }

  submitEmployee(form: NgForm): void {
    this.errorMessage.set('');
    this.employeeSuccess.set('');
    if (!this.canManageEmployees() || form.invalid || this.savingEmployee()) {
      form.control.markAllAsTouched();
      return;
    }

    this.savingEmployee.set(true);
    this.api.registerWorkspaceUser(this.employeeForm).subscribe({
      next: (created) => {
        this.employeeSuccess.set(`Employee account created for ${created.firstName} ${created.lastName}.`);
        this.employeeForm = { firstName: '', lastName: '', email: '', password: '', roleKey: this.roles()[0]?.roleKey ?? '' };
        form.resetForm(this.employeeForm);
        this.savingEmployee.set(false);
        this.loadEmployees();
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveApiError(error, 'Employee account could not be created.'));
        this.savingEmployee.set(false);
      }
    });
  }

  beginNewRole(): void {
    this.isNewRole.set(true);
    this.selectedRoleKey.set('');
    this.roleSuccess.set('');
    this.errorMessage.set('');
    this.roleForm = { roleKey: '', title: '', description: '', permissionKeys: [] };
  }

  selectRole(role: TenantRoleAccount): void {
    this.isNewRole.set(false);
    this.selectedRoleKey.set(role.roleKey);
    this.roleSuccess.set('');
    this.errorMessage.set('');
    this.roleForm = {
      roleKey: role.roleKey,
      title: role.title,
      description: role.description ?? '',
      permissionKeys: [...role.permissionKeys]
    };
  }

  updateNewRoleKey(title: string): void {
    if (!this.isNewRole()) return;
    this.roleForm = {
      ...this.roleForm,
      title,
      roleKey: title.trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_+|_+$/g, '').slice(0, 50)
    };
  }

  toggleRolePermission(key: string, checked: boolean): void {
    const selected = new Set(this.roleForm.permissionKeys);
    if (checked) selected.add(key);
    else selected.delete(key);
    this.roleForm = { ...this.roleForm, permissionKeys: [...selected] };
  }

  saveRole(form: NgForm): void {
    this.errorMessage.set('');
    this.roleSuccess.set('');
    if (!this.canManageRoles() || form.invalid || this.savingRole()) {
      form.control.markAllAsTouched();
      return;
    }
    if (!this.roleForm.roleKey) {
      this.errorMessage.set('Add a role title using English letters or numbers so FlexCRM can create its internal role key.');
      return;
    }

    this.savingRole.set(true);
    const request = { ...this.roleForm };
    const save$ = this.isNewRole()
      ? this.api.createWorkspaceRole(request)
      : this.api.updateWorkspaceRole(this.selectedRoleKey(), request);

    save$.subscribe({
      next: (savedRole) => {
        this.roleSuccess.set(this.isNewRole()
          ? `Role “${savedRole.title}” created.`
          : `Role “${savedRole.title}” updated.`);
        this.savingRole.set(false);
        this.loadRoles(savedRole.roleKey);
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveApiError(error, 'Role could not be saved.'));
        this.savingRole.set(false);
      }
    });
  }

  private loadWorkspaceAccess(): void {
    this.loading.set(true);
    this.activeTab.set(this.canReadEmployees() ? 'employees' : 'roles');
    let pending = 0;
    const done = (): void => {
      pending -= 1;
      if (pending === 0) this.loading.set(false);
    };

    if (this.canReadEmployees()) {
      pending += 1;
      this.api.listTenantEmployees().pipe(finalize(done)).subscribe({
        next: (employees) => this.employees.set(employees),
        error: (error: unknown) => this.errorMessage.set(resolveApiError(error, 'Employees could not be loaded.'))
      });
    }

    if (this.canReadRoles()) {
      pending += 1;
      this.api.listWorkspaceRoles().pipe(finalize(done)).subscribe({
        next: (roles) => {
          this.roles.set(roles);
          const defaultRole = roles.find((role) => role.roleKey === 'SALES_REP') ?? roles[0];
          if (defaultRole && !this.employeeForm.roleKey) this.employeeForm.roleKey = defaultRole.roleKey;
          if (roles.length > 0 && !this.selectedRoleKey()) this.selectRole(roles[0]);
        },
        error: (error: unknown) => this.errorMessage.set(resolveApiError(error, 'Company roles could not be loaded.'))
      });
    }

    if (this.canManageRoles()) {
      pending += 1;
      this.api.listWorkspacePermissions().pipe(finalize(done)).subscribe({
        next: (permissions) => this.permissions.set(permissions),
        error: (error: unknown) => this.errorMessage.set(resolveApiError(error, 'Available permissions could not be loaded.'))
      });
    }

    if (pending === 0) {
      this.loading.set(false);
    }
  }

  private loadEmployees(): void {
    this.api.listTenantEmployees().subscribe({
      next: (employees) => this.employees.set(employees),
      error: (error: unknown) => this.errorMessage.set(resolveApiError(error, 'Employees could not be refreshed.'))
    });
  }

  private loadRoles(selectKey?: string): void {
    this.api.listWorkspaceRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        const selected = roles.find((role) => role.roleKey === (selectKey ?? this.selectedRoleKey())) ?? roles[0];
        if (selected) this.selectRole(selected);
        else this.beginNewRole();
      },
      error: (error: unknown) => this.errorMessage.set(resolveApiError(error, 'Company roles could not be refreshed.'))
    });
  }
}

function humanize(value: string): string {
  return value.split(/[._-]/).filter(Boolean).map((part) =>
    part.charAt(0).toUpperCase() + part.slice(1)
  ).join(' ');
}

function resolveApiError(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) return apiMessage;
    if (error.status === 0) return 'FlexCRM backend is not reachable. Start it, then try again.';
    if (error.status === 401) return 'Your session expired. Sign in again to continue.';
    if (error.status === 403) return 'Your company role does not have access to this action.';
  }
  return fallback;
}
