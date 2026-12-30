import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { DashboardApiService, DashboardOverview } from '../../core/api/dashboard-api.service';
import { CrmTaskApiService, CrmTaskRecord } from '../../core/api/crm-task-api.service';

@Component({
  selector: 'app-overview',
  imports: [RouterLink],
  templateUrl: './overview.html'
})
export class OverviewPageComponent {
  private readonly currentUserService = inject(CurrentUserService);
  private readonly dashboardApi = inject(DashboardApiService);
  private readonly taskApi = inject(CrmTaskApiService);

  readonly sessionStatus = this.currentUserService.status;
  readonly user = this.currentUserService.user;
  readonly dashboard = signal<DashboardOverview | null>(null);
  readonly dashboardLoading = signal(false);
  readonly dashboardUnavailable = signal(false);
  readonly myUpcomingTasks = signal<CrmTaskRecord[]>([]);
  readonly tasksLoading = signal(false);
  readonly tasksUnavailable = signal(false);
  private overviewRequested = false;
  private tasksRequested = false;

  constructor() {
    effect(() => {
      if (this.sessionStatus() !== 'authenticated' || !this.hasPermission('dashboard.read') || this.overviewRequested) return;
      this.overviewRequested = true;
      this.dashboardLoading.set(true);
      this.dashboardApi.getOverview().subscribe({
        next: (overview) => {
          this.dashboard.set(overview);
          this.dashboardLoading.set(false);
        },
        error: () => {
          this.dashboardUnavailable.set(true);
          this.dashboardLoading.set(false);
        }
      });
    });
    effect(() => {
      if (this.sessionStatus() !== 'authenticated' || !this.hasPermission('tasks.read') || this.tasksRequested) return;
      this.tasksRequested = true;
      this.tasksLoading.set(true);
      this.taskApi.myUpcoming().subscribe({
        next: (tasks) => { this.myUpcomingTasks.set(tasks); this.tasksLoading.set(false); },
        error: () => { this.tasksUnavailable.set(true); this.tasksLoading.set(false); }
      });
    });
  }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  hasAnyPermission(...permissions: string[]): boolean {
    return permissions.some((permission) => this.hasPermission(permission));
  }

  monthlyBarHeight(total: number): number {
    const max = Math.max(0, ...(this.dashboard()?.leadsByMonth.map((point) => point.total) ?? []));
    return total === 0 || max === 0 ? 0 : Math.max(8, Math.round((total / max) * 100));
  }

  sourceShare(total: number): number {
    const allSources = this.dashboard()?.leadsBySource.reduce((sum, source) => sum + source.total, 0) ?? 0;
    return allSources === 0 ? 0 : Math.round((total / allSources) * 100);
  }

  formatCurrency(amount: number, currency: string): string {
    try {
      return new Intl.NumberFormat('en', { style: 'currency', currency, maximumFractionDigits: 0 }).format(amount);
    } catch {
      return `${amount.toLocaleString('en')} ${currency}`;
    }
  }

  taskIsOverdue(task: CrmTaskRecord): boolean {
    return task.status !== 'COMPLETED' && task.status !== 'CANCELLED' && task.dueDate < localDateKey();
  }

  formatDueDate(date: string): string {
    const [year, month, day] = date.split('-').map(Number);
    return new Intl.DateTimeFormat('en', { month: 'short', day: 'numeric' })
      .format(new Date(year, month - 1, day, 12));
  }
}

function localDateKey(): string {
  const date = new Date();
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0') + '-' + String(date.getDate()).padStart(2, '0');
}
