import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthApiService } from '../../core/auth/auth-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { PlatformApiService, PlatformTenant, PlatformTenantStatus } from '../../core/api/platform-api.service';

@Component({
  selector: 'app-platform-home',
  imports: [RouterLink],
  templateUrl: './platform-home.html'
})
export class PlatformHomePageComponent {
  private readonly currentUser = inject(CurrentUserService);
  private readonly authApi = inject(AuthApiService);
  private readonly platformApi = inject(PlatformApiService);
  private readonly router = inject(Router);
  private companyListRequested = false;

  readonly platformUser = this.currentUser.platformUser;
  readonly sessionStatus = this.currentUser.status;
  readonly accountType = this.currentUser.accountType;
  readonly companies = signal<PlatformTenant[]>([]);
  readonly companiesLoading = signal(false);
  readonly companyError = signal('');
  readonly needsReviewOpen = signal(false);
  readonly reviewingCompanyId = signal<string | null>(null);
  readonly reviewStatus = signal<PlatformTenantStatus>('ACTIVE');
  readonly statusSaving = signal(false);
  readonly companiesNeedingReview = computed(() => this.companies().filter((company) =>
    company.status === 'PENDING' || company.status === 'SUSPENDED'
  ));
  readonly canManageCompanies = computed(() =>
    this.platformUser()?.permissions.includes('platform.companies.manage') ?? false
  );
  readonly canSupportTenantUsers = computed(() =>
    this.platformUser()?.permissions.includes('platform.tenant-users.manage') ?? false
  );
  readonly activeCompanyCount = computed(() =>
    this.companies().filter((company) => company.status === 'ACTIVE').length
  );
  readonly attentionCompanyCount = computed(() =>
    this.companies().filter((company) =>
      company.status === 'PENDING' || company.status === 'SUSPENDED'
    ).length
  );

  constructor() {
    this.currentUser.load();
    effect(() => {
      if (this.sessionStatus() === 'authenticated' && this.accountType() === 'TENANT') {
        this.router.navigateByUrl('/overview');
        return;
      }

      const mayListCompanies = this.canManageCompanies() || this.canSupportTenantUsers();
      if (this.sessionStatus() === 'authenticated' && mayListCompanies && !this.companyListRequested) {
        this.companyListRequested = true;
        this.loadCompanies();
      }
    });
  }

  statusLabel(status: string): string {
    return status.charAt(0) + status.slice(1).toLowerCase();
  }

  toggleNeedsReview(): void {
    this.needsReviewOpen.update((isOpen) => !isOpen);
    if (!this.needsReviewOpen()) this.reviewingCompanyId.set(null);
    if (this.needsReviewOpen()) {
      window.setTimeout(() => document.getElementById('needs-review-panel')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' }), 0);
    }
  }

  review(company: PlatformTenant): void {
    this.reviewingCompanyId.set(company.id);
    this.reviewStatus.set('ACTIVE');
    this.companyError.set('');
  }

  openReviewForCompany(company: PlatformTenant): void {
    this.needsReviewOpen.set(true);
    this.review(company);
    window.setTimeout(() => document.getElementById('needs-review-panel')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' }), 0);
  }

  saveCompanyStatus(company: PlatformTenant): void {
    if (this.statusSaving()) return;
    this.statusSaving.set(true);
    this.companyError.set('');
    this.platformApi.updateTenantStatus(company.id, this.reviewStatus()).subscribe({
      next: (updated) => {
        this.companies.update((items) => items.map((item) => item.id === updated.id ? updated : item));
        this.reviewingCompanyId.set(null);
        this.companyError.set('');
        this.statusSaving.set(false);
      },
      error: () => {
        this.companyError.set('Company status could not be updated. Check your access and try again.');
        this.statusSaving.set(false);
      }
    });
  }

  closeNeedsReview(): void {
    this.needsReviewOpen.set(false);
    this.reviewingCompanyId.set(null);
  }

  signOut(): void {
    this.authApi.logout().subscribe({
      next: () => {
        this.currentUser.clearSession();
        this.router.navigateByUrl('/login');
      }
    });
  }

  private loadCompanies(): void {
    this.companiesLoading.set(true);
    this.companyError.set('');
    this.platformApi.listTenants().subscribe({
      next: (companies) => {
        this.companies.set(companies);
        this.companiesLoading.set(false);
      },
      error: () => {
        this.companyError.set('Company workspaces could not be loaded. Check the backend, then refresh this page.');
        this.companiesLoading.set(false);
      }
    });
  }
}
