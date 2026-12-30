import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { AuthApiService, CompanyOnboardingRequest } from '../../core/auth/auth-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

@Component({
  selector: 'app-company-registration',
  imports: [FormsModule, RouterLink],
  templateUrl: './company-registration.html'
})
export class CompanyRegistrationPageComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly currentUser = inject(CurrentUserService);
  private readonly router = inject(Router);

  readonly submitting = signal(false);
  readonly errorMessage = signal('');

  form = {
    companyName: '',
    tenantSlug: '',
    firstName: '',
    lastName: '',
    email: '',
    password: ''
  };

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

    this.submitting.set(true);
    const request: CompanyOnboardingRequest = { ...this.form };

    this.authApi.onboardCompany(request).pipe(
      switchMap(() => this.authApi.login({
        tenantSlug: request.tenantSlug,
        email: request.email,
        password: request.password
      }))
    ).subscribe({
      next: (session) => {
        this.currentUser.setAuthenticatedAccount(session);
        this.router.navigateByUrl(
          session.accountType === 'PLATFORM' ? '/platform' : '/overview'
        );
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveErrorMessage(
          error,
          'Company registration could not be completed.'
        ));
        this.submitting.set(false);
      }
    });
  }
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) {
      return apiMessage;
    }
    if (error.status === 0) {
      return 'FlexCRM backend is not reachable. Start the backend, then try again.';
    }
  }

  return fallback;
}
