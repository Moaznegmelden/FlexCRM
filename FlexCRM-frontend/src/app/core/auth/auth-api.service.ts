import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export interface CompanyOnboardingRequest {
  companyName: string;
  tenantSlug: string;
  firstName: string;
  lastName: string;
  email: string;
  password: string;
}

export interface CompanyOnboardingResponse {
  tenantId: string;
  companyName: string;
  tenantSlug: string;
  ownerId: string;
  firstName: string;
  lastName: string;
  email: string;
  initialRoleTitle: string;
  createdAt: string;
}

export interface LoginRequest {
  tenantSlug: string;
  email: string;
  password: string;
}

export interface AuthenticatedSession {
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

export interface PlatformAuthenticatedSession {
  accountType: 'PLATFORM';
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  owner: boolean;
  permissions: string[];
}

export type LoginSession = AuthenticatedSession | PlatformAuthenticatedSession;

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly http = inject(HttpClient);

  onboardCompany(request: CompanyOnboardingRequest): Observable<CompanyOnboardingResponse> {
    return this.requestCsrfToken().pipe(
      switchMap(() => this.http.post<CompanyOnboardingResponse>('/api/onboarding', request))
    );
  }

  login(request: LoginRequest): Observable<LoginSession> {
    return this.requestCsrfToken().pipe(
      switchMap(() =>
        this.http.post<LoginSession>('/api/auth/login', request)
      )
    );
  }

  logout(): Observable<void> {
    return this.requestCsrfToken().pipe(
      switchMap(() => this.http.post<void>('/api/auth/logout', {}))
    );
  }

  private requestCsrfToken(): Observable<void> {
    return this.http.get('/api/auth/csrf').pipe(map(() => undefined));
  }
}
