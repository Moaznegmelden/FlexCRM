import { Component, computed, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { AuthApiService } from '../../core/auth/auth-api.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-main-layout',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './main-layout.html'
})
export class MainLayoutComponent {
  private readonly currentUserService = inject(CurrentUserService);
  private readonly authApi = inject(AuthApiService);
  private readonly router = inject(Router);

  readonly user = this.currentUserService.user;
  readonly sessionStatus = this.currentUserService.status;
  readonly sidebarCollapsed = signal(false);
  readonly mobileSidebarOpen = signal(false);

  readonly tenantLabel = computed(
    () => this.user()?.tenantName ?? 'Workspace'
  );

  readonly employeeLabel = computed(() => {
    const user = this.user();
    if (!user) return this.accountLabel();

    return [user.firstName, user.lastName].filter(Boolean).join(' ') || user.email;
  });

  readonly employeeRoleLabel = computed(() =>
    this.user()?.roleTitles.join(', ') || 'Role not assigned'
  );

  readonly accountLabel = computed(() => {
    if (this.user()) return this.user()!.email;
    if (this.sessionStatus() === 'loading') return 'Loading account…';
    if (this.sessionStatus() === 'anonymous') return 'Sign in required';
    return 'Account unavailable';
  });

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  hasAnyPermission(permissions: string[]): boolean {
    return permissions.some((permission) => this.hasPermission(permission));
  }

  constructor() {
    this.currentUserService.load();
    effect(() => {
      if (this.sessionStatus() === 'authenticated'
          && this.currentUserService.accountType() === 'PLATFORM') {
        this.router.navigateByUrl('/platform');
      }
    });
  }

  toggleSidebar(): void {
    this.sidebarCollapsed.update((value) => !value);
  }

  toggleMobileSidebar(): void {
    this.mobileSidebarOpen.update((value) => !value);
  }

  signOut(): void {
    this.authApi.logout().subscribe({
      next: () => {
        this.currentUserService.clearSession();
        this.router.navigateByUrl('/login');
      }
    });
  }
}
