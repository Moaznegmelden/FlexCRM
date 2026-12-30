import { HttpErrorResponse, HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';

export interface CurrentUserContext {
  accountType: 'TENANT';
  userId: string;
  tenantId: string;
  tenantName: string;
  tenantSlug: string;
  firstName: string;
  lastName: string;
  email: string;
  roles: string[];
  roleTitles: string[];
  permissions: string[];
}

export interface PlatformUserContext {
  accountType: 'PLATFORM';
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  owner: boolean;
  permissions: string[];
}

export type AuthenticatedAccount = CurrentUserContext | PlatformUserContext;

export type SessionStatus = 'loading' | 'authenticated' | 'anonymous' | 'unavailable';

@Injectable({ providedIn: 'root' })
export class CurrentUserService {
  private readonly http = inject(HttpClient);
  private initialized = false;

  readonly user = signal<CurrentUserContext | null>(null);
  readonly platformUser = signal<PlatformUserContext | null>(null);
  readonly accountType = signal<'TENANT' | 'PLATFORM' | null>(null);
  readonly status = signal<SessionStatus>('loading');

  load(): void {
    if (this.initialized) return;
    this.initialized = true;

    this.fetchCurrentUser();
  }

  setAuthenticatedUser(user: CurrentUserContext): void {
    this.setAuthenticatedAccount(user);
  }

  setAuthenticatedAccount(account: AuthenticatedAccount): void {
    this.initialized = true;
    if (account.accountType === 'PLATFORM') {
      this.user.set(null);
      this.platformUser.set(account);
    } else {
      this.user.set(account);
      this.platformUser.set(null);
    }
    this.accountType.set(account.accountType);
    this.status.set('authenticated');
  }

  clearSession(): void {
    this.initialized = true;
    this.user.set(null);
    this.platformUser.set(null);
    this.accountType.set(null);
    this.status.set('anonymous');
  }

  private fetchCurrentUser(): void {
    this.http.get<AuthenticatedAccount>('/api/auth/me').subscribe({
      next: (account) => {
        this.setAuthenticatedAccount(account);
      },
      error: (error: HttpErrorResponse) => {
        this.user.set(null);
        this.platformUser.set(null);
        this.accountType.set(null);
        this.status.set(error.status === 401 ? 'anonymous' : 'unavailable');
      }
    });
  }
}
