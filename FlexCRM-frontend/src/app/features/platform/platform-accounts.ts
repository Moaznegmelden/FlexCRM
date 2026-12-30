import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { CurrentUserService } from '../../core/auth/current-user.service';
import {
  CreatePlatformUserRequest,
  CreateTenantEmployeeRequest,
  PLATFORM_PERMISSION_OPTIONS,
  PlatformApiService,
  PlatformPermissionKey,
  PlatformTenant,
  PlatformTenantRole,
  PlatformUserAccount
} from '../../core/api/platform-api.service';

@Component({
  selector: 'app-platform-accounts',
  imports: [FormsModule, RouterLink],
  templateUrl: './platform-accounts.html',
  styleUrl: './platform-accounts.scss'
})
export class PlatformAccountsPageComponent {
  private readonly currentUser = inject(CurrentUserService);
  private readonly platformApi = inject(PlatformApiService);
  private readonly router = inject(Router);
  private dataLoaded = false;

  readonly platformUser = this.currentUser.platformUser;
  readonly sessionStatus = this.currentUser.status;
  readonly permissionOptions = PLATFORM_PERMISSION_OPTIONS;
  readonly platformUsers = signal<PlatformUserAccount[]>([]);
  readonly tenants = signal<PlatformTenant[]>([]);
  readonly activeTenants = computed(() =>
    this.tenants().filter((tenant) => tenant.status === 'ACTIVE')
  );
  readonly tenantRoles = signal<PlatformTenantRole[]>([]);
  readonly pageError = signal('');
  readonly staffError = signal('');
  readonly supportError = signal('');
  readonly staffSuccess = signal('');
  readonly supportSuccess = signal('');
  readonly loadingData = signal(false);
  readonly creatingStaff = signal(false);
  readonly creatingSupportUser = signal(false);

  readonly canManagePlatformUsers = computed(() =>
    this.platformUser()?.permissions.includes('platform.users.manage') ?? false
  );
  readonly canSupportTenantUsers = computed(() =>
    this.platformUser()?.permissions.includes('platform.tenant-users.manage') ?? false
  );
  readonly availablePlatformPermissions = computed(() => {
    const account = this.platformUser();
    if (!account) return [];
    return this.permissionOptions.filter(
      (option) => account.owner || account.permissions.includes(option.key)
    );
  });

  staffForm: CreatePlatformUserRequest = {
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    permissions: []
  };

  supportForm: CreateTenantEmployeeRequest & { tenantId: string } = {
    tenantId: '',
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    roleKey: ''
  };

  constructor() {
    this.currentUser.load();
    effect(() => {
      const status = this.sessionStatus();
      const accountType = this.currentUser.accountType();
      if (status === 'anonymous') {
        this.router.navigateByUrl('/login');
        return;
      }
      if (status === 'authenticated' && accountType === 'TENANT') {
        this.router.navigateByUrl('/overview');
        return;
      }
      if (this.platformUser() && !this.dataLoaded) {
        this.dataLoaded = true;
        this.loadData();
      }
    });
  }

  togglePlatformPermission(permission: PlatformPermissionKey, checked: boolean): void {
    const current = new Set(this.staffForm.permissions);
    if (checked) current.add(permission);
    else current.delete(permission);
    this.staffForm = { ...this.staffForm, permissions: [...current] };
  }

  onTenantChanged(tenantId: string): void {
    this.supportForm = { ...this.supportForm, tenantId, roleKey: '' };
    this.tenantRoles.set([]);
    this.supportError.set('');
    this.supportSuccess.set('');
    if (!tenantId) return;

    this.platformApi.listTenantRoles(tenantId).subscribe({
      next: (roles) => {
        this.tenantRoles.set(roles);
        this.supportForm = { ...this.supportForm, roleKey: roles[0]?.roleKey ?? '' };
      },
      error: (error: unknown) => {
        this.supportError.set(resolveApiMessage(error, 'Company roles could not be loaded.'));
      }
    });
  }

  submitPlatformStaff(form: NgForm): void {
    this.staffError.set('');
    this.staffSuccess.set('');
    if (form.invalid || this.creatingStaff()) {
      form.control.markAllAsTouched();
      return;
    }
    if (this.staffForm.permissions.length === 0) {
      this.staffError.set('Choose at least one Platform permission.');
      return;
    }

    this.creatingStaff.set(true);
    this.platformApi.createPlatformUser(this.staffForm).subscribe({
      next: (created) => {
        this.staffSuccess.set(`Platform account created for ${created.firstName} ${created.lastName}.`);
        this.staffForm = {
          firstName: '',
          lastName: '',
          email: '',
          password: '',
          permissions: []
        };
        form.resetForm();
        this.creatingStaff.set(false);
        this.refreshPlatformUsers();
      },
      error: (error: unknown) => {
        this.staffError.set(resolveApiMessage(error, 'Platform account could not be created.'));
        this.creatingStaff.set(false);
      }
    });
  }

  submitSupportUser(form: NgForm): void {
    this.supportError.set('');
    this.supportSuccess.set('');
    if (form.invalid || this.creatingSupportUser()) {
      form.control.markAllAsTouched();
      return;
    }

    const { tenantId, ...request } = this.supportForm;
    this.creatingSupportUser.set(true);
    this.platformApi.createTenantEmployee(tenantId, request).subscribe({
      next: (created) => {
        const tenantName = this.tenants().find((tenant) => tenant.id === tenantId)?.name;
        this.supportSuccess.set(
          `Employee account created for ${tenantName ?? 'the selected company'} (${created.email}).`
        );
        this.supportForm = {
          tenantId,
          firstName: '',
          lastName: '',
          email: '',
          password: '',
          roleKey: request.roleKey
        };
        form.resetForm({ ...this.supportForm });
        this.creatingSupportUser.set(false);
      },
      error: (error: unknown) => {
        this.supportError.set(resolveApiMessage(error, 'Employee account could not be created.'));
        this.creatingSupportUser.set(false);
      }
    });
  }

  private loadData(): void {
    this.loadingData.set(true);
    let pendingRequests = 0;
    const completeOne = (): void => {
      pendingRequests -= 1;
      if (pendingRequests === 0) this.loadingData.set(false);
    };

    if (this.canManagePlatformUsers()) {
      pendingRequests += 1;
      this.platformApi.listPlatformUsers().pipe(finalize(completeOne)).subscribe({
        next: (users) => this.platformUsers.set(users),
        error: (error: unknown) => this.pageError.set(
          resolveApiMessage(error, 'Platform accounts could not be loaded.')
        )
      });
    }

    if (this.canSupportTenantUsers()) {
      pendingRequests += 1;
      this.platformApi.listTenants().pipe(finalize(completeOne)).subscribe({
        next: (tenants) => this.tenants.set(tenants),
        error: (error: unknown) => this.pageError.set(
          resolveApiMessage(error, 'Company workspaces could not be loaded.')
        )
      });
    }

    if (pendingRequests === 0) this.loadingData.set(false);
  }

  private refreshPlatformUsers(): void {
    this.platformApi.listPlatformUsers().subscribe({
      next: (users) => this.platformUsers.set(users),
      error: (error: unknown) => this.pageError.set(
        resolveApiMessage(error, 'The account was created, but the list could not be refreshed.')
      )
    });
  }
}

function resolveApiMessage(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) return apiMessage;
    if (error.status === 0) {
      return 'FlexCRM backend is not reachable. Start it, then try again.';
    }
    if (error.status === 403) return 'Your Platform account does not have permission for this action.';
  }
  return fallback;
}
