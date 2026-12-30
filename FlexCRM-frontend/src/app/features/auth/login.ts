import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthApiService, LoginRequest } from '../../core/auth/auth-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html'
})
export class LoginPageComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly currentUser = inject(CurrentUserService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly submitting = signal(false);
  readonly errorMessage = signal('');

  form: LoginRequest = {
    tenantSlug: this.route.snapshot.queryParamMap.get('tenantSlug') ?? '',
    email: this.route.snapshot.queryParamMap.get('email') ?? '',
    password: ''
  };

  submit(form: NgForm): void {
    this.errorMessage.set('');
    if (form.invalid || this.submitting()) {
      form.control.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.authApi.login(this.form).subscribe({
      next: (session) => {
        this.currentUser.setAuthenticatedAccount(session);
        this.router.navigateByUrl(
          session.accountType === 'PLATFORM' ? '/platform' : '/overview',
          { replaceUrl: true }
        );
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveErrorMessage(error));
        this.submitting.set(false);
      }
    });
  }
}

function resolveErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) {
      return apiMessage;
    }
    if (error.status === 0) {
      return 'FlexCRM backend is not reachable. Start the backend, then try again.';
    }
  }

  return 'Sign in could not be completed. Check the workspace address and credentials.';
}
