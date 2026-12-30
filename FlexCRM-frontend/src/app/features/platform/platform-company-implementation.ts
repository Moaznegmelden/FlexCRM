import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthApiService, CompanyOnboardingResponse } from '../../core/auth/auth-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

@Component({
  selector: 'app-platform-company-implementation',
  imports: [FormsModule, RouterLink],
  templateUrl: './platform-company-implementation.html',
  styleUrl: './platform-company-implementation.scss'
})
export class PlatformCompanyImplementationPageComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly currentUser = inject(CurrentUserService);
  private readonly router = inject(Router);

  readonly platformUser = this.currentUser.platformUser;
  readonly sessionStatus = this.currentUser.status;
  readonly canManageCompanies = computed(() =>
    this.platformUser()?.permissions.includes('platform.companies.manage') ?? false
  );
  readonly submitting = signal(false);
  readonly errorMessage = signal('');
  readonly completedCompany = signal<CompanyOnboardingResponse | null>(null);

  form = {
    companyName: '',
    tenantSlug: '',
    firstName: '',
    lastName: '',
    email: '',
    password: ''
  };

  constructor() {
    this.currentUser.load();
    effect(() => {
      if (this.sessionStatus() === 'authenticated' && this.currentUser.accountType() === 'TENANT') {
        this.router.navigateByUrl('/overview');
      } else if (this.sessionStatus() === 'anonymous') {
        this.router.navigateByUrl('/login');
      }
    });
  }

  updateSlug(): void {
    this.form.tenantSlug = this.form.tenantSlug
      .trim()
      .toLowerCase()
      .replace(/\s+/g, '-');
  }

  submit(form: NgForm): void {
    this.errorMessage.set('');
    if (form.invalid || this.submitting()) {
      form.control.markAllAsTouched();
      return;
    }
    if (!this.canManageCompanies()) {
      this.errorMessage.set('Your Platform account does not have permission to implement companies.');
      return;
    }

    this.submitting.set(true);
    this.authApi.onboardCompany({ ...this.form }).subscribe({
      next: (company) => {
        this.completedCompany.set(company);
        this.form.password = '';
        this.submitting.set(false);
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveApiMessage(error));
        this.submitting.set(false);
      }
    });
  }

  prepareAdministratorSignIn(company: CompanyOnboardingResponse): void {
    this.router.navigate(['/login'], {
      queryParams: { tenantSlug: company.tenantSlug, email: company.email }
    });
  }

}

function resolveApiMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) return apiMessage;
    if (error.status === 0) return 'FlexCRM backend is not reachable. Start it, then try again.';
    if (error.status === 401) return 'Your Platform session expired. Sign in again to continue.';
    if (error.status === 403) return 'Your Platform account cannot implement company workspaces.';
  }
  return 'Company implementation could not be completed. Check the details and try again.';
}
