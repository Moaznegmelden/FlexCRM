import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { CrmTaskApiService, CrmTaskAssignee, CrmTaskPriority, CrmTaskRecord, CrmTaskStatus, CrmTaskTargetType, SaveCrmTaskRequest } from '../../core/api/crm-task-api.service';
import { CrmDirectoryApiService, CrmContactRecord, CrmDealRecord } from '../../core/api/crm-directory-api.service';
import { LeadApiService, LeadRecord } from '../../core/api/lead-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

type TaskFilter = 'ALL' | 'MY_TASKS' | 'OPEN' | 'OVERDUE' | 'COMPLETED';
type TaskTargetSelection = 'NONE' | CrmTaskTargetType;
interface TaskForm {
  title: string;
  description: string;
  dueDate: string;
  priority: CrmTaskPriority;
  assignedToUserId: string;
  targetType: TaskTargetSelection;
  targetId: string;
}
interface TaskTargetOption { id: string; label: string; }

@Component({
  selector: 'app-crm-tasks',
  imports: [FormsModule],
  templateUrl: './tasks.html',
  styleUrl: './tasks.scss'
})
export class CrmTasksPageComponent {
  private readonly api = inject(CrmTaskApiService);
  private readonly directoryApi = inject(CrmDirectoryApiService);
  private readonly leadApi = inject(LeadApiService);
  private readonly currentUser = inject(CurrentUserService);

  readonly user = this.currentUser.user;
  readonly tasks = signal<CrmTaskRecord[]>([]);
  readonly assignees = signal<CrmTaskAssignee[]>([]);
  readonly leads = signal<LeadRecord[]>([]);
  readonly contacts = signal<CrmContactRecord[]>([]);
  readonly deals = signal<CrmDealRecord[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly search = signal('');
  readonly filter = signal<TaskFilter>('OPEN');
  readonly editingId = signal<string | null>(null);
  readonly form: TaskForm = emptyTaskForm();

  readonly openCount = computed(() => this.tasks().filter((task) => task.status === 'OPEN' || task.status === 'IN_PROGRESS').length);
  readonly overdueCount = computed(() => this.tasks().filter((task) => this.isOverdue(task)).length);
  readonly completedCount = computed(() => this.tasks().filter((task) => task.status === 'COMPLETED').length);
  readonly filteredTasks = computed(() => {
    const query = this.search().trim().toLowerCase();
    const userId = this.user()?.userId;
    return this.tasks().filter((task) => {
      const filter = this.filter();
      if (filter === 'MY_TASKS' && task.assignedToUserId !== userId) return false;
      if (filter === 'OPEN' && task.status !== 'OPEN' && task.status !== 'IN_PROGRESS') return false;
      if (filter === 'OVERDUE' && !this.isOverdue(task)) return false;
      if (filter === 'COMPLETED' && task.status !== 'COMPLETED') return false;
      if (!query) return true;
      return [task.title, task.description, task.assignedToName, task.targetName, task.status, task.priority]
        .some((value) => value?.toLowerCase().includes(query));
    });
  });
  readonly targetOptions = computed<TaskTargetOption[]>(() => {
    const type = this.form.targetType;
    if (type === 'LEAD') return this.leads().map((lead) => ({ id: lead.id, label: lead.firstName + ' ' + lead.lastName }));
    if (type === 'CONTACT') return this.contacts().map((contact) => ({ id: contact.id, label: contact.firstName + ' ' + contact.lastName }));
    if (type === 'DEAL') return this.deals().map((deal) => ({ id: deal.id, label: deal.title + ' · ' + deal.contactName }));
    return [];
  });

  constructor() {
    this.currentUser.load();
    this.form.assignedToUserId = this.user()?.userId ?? '';
    this.loadTasks();
    this.loadAssignees();
    this.loadTargets();
  }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  loadTasks(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.list().subscribe({
      next: (items) => { this.tasks.set(items); this.loading.set(false); },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'Tasks could not be loaded.')); this.loading.set(false); }
    });
  }

  submit(form: NgForm): void {
    this.error.set('');
    this.success.set('');
    if (form.invalid || this.saving()) { form.control.markAllAsTouched(); return; }
    this.saving.set(true);
    const request: SaveCrmTaskRequest = {
      title: this.form.title.trim(),
      description: optional(this.form.description),
      dueDate: this.form.dueDate,
      priority: this.form.priority,
      assignedToUserId: this.form.assignedToUserId,
      targetType: this.form.targetType === 'NONE' ? null : this.form.targetType,
      targetId: this.form.targetType === 'NONE' ? null : this.form.targetId
    };
    const id = this.editingId();
    const operation = id ? this.api.update(id, request) : this.api.create(request);
    operation.subscribe({
      next: (saved) => {
        this.tasks.update((items) => id ? items.map((task) => task.id === saved.id ? saved : task) : [...items, saved].sort(byDueDate));
        this.success.set(id ? 'Task updated.' : 'Task created and assigned.');
        this.cancel(form);
        this.saving.set(false);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The task could not be saved.')); this.saving.set(false); }
    });
  }

  edit(task: CrmTaskRecord): void {
    this.editingId.set(task.id);
    Object.assign(this.form, {
      title: task.title,
      description: task.description ?? '',
      dueDate: task.dueDate,
      priority: task.priority,
      assignedToUserId: task.assignedToUserId,
      targetType: task.targetType ?? 'NONE',
      targetId: task.targetId ?? ''
    });
    this.error.set('');
    this.success.set('');
  }

  cancel(form?: NgForm): void {
    this.editingId.set(null);
    Object.assign(this.form, emptyTaskForm(this.user()?.userId ?? ''));
    form?.resetForm(this.form);
  }

  changeTargetType(type: TaskTargetSelection): void {
    this.form.targetType = type;
    this.form.targetId = '';
  }

  changeStatus(task: CrmTaskRecord, status: CrmTaskStatus): void {
    this.error.set('');
    this.api.updateStatus(task.id, status).subscribe({
      next: (updated) => {
        this.tasks.update((items) => items.map((item) => item.id === updated.id ? updated : item).sort(byDueDate));
        this.success.set(status === 'COMPLETED' ? 'Task marked completed.' : 'Task status updated.');
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'The task status could not be changed.'))
    });
  }

  remove(task: CrmTaskRecord): void {
    if (!window.confirm('Delete the task “' + task.title + '”?')) return;
    this.api.delete(task.id).subscribe({
      next: () => {
        this.tasks.update((items) => items.filter((item) => item.id !== task.id));
        this.success.set('Task deleted.');
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'The task could not be deleted.'))
    });
  }

  isOverdue(task: CrmTaskRecord): boolean {
    return task.status !== 'COMPLETED' && task.status !== 'CANCELLED' && task.dueDate < localDateKey();
  }

  formatDate(date: string): string {
    const [year, month, day] = date.split('-').map(Number);
    return new Intl.DateTimeFormat('en', { month: 'short', day: 'numeric', year: 'numeric' })
      .format(new Date(year, month - 1, day, 12));
  }

  private loadAssignees(): void {
    if (!this.hasPermission('tasks.create') && !this.hasPermission('tasks.read')) return;
    this.api.assignees().subscribe({
      next: (items) => {
        this.assignees.set(items);
        if (!this.form.assignedToUserId) this.form.assignedToUserId = this.user()?.userId ?? items[0]?.id ?? '';
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'Workspace employees could not be loaded.'))
    });
  }

  private loadTargets(): void {
    if (this.hasPermission('leads.read')) {
      this.leadApi.list().subscribe({ next: (items) => this.leads.set(items), error: () => undefined });
    }
    if (this.hasPermission('contacts.read')) {
      this.directoryApi.listContacts().subscribe({ next: (items) => this.contacts.set(items), error: () => undefined });
    }
    if (this.hasPermission('deals.read')) {
      this.directoryApi.listDeals().subscribe({ next: (items) => this.deals.set(items), error: () => undefined });
    }
  }
}

function emptyTaskForm(assignedToUserId = ''): TaskForm {
  return { title: '', description: '', dueDate: '', priority: 'NORMAL', assignedToUserId, targetType: 'NONE', targetId: '' };
}

function optional(value: string): string | null {
  const cleaned = value.trim();
  return cleaned || null;
}

function localDateKey(): string {
  const date = new Date();
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return year + '-' + month + '-' + day;
}

function byDueDate(a: CrmTaskRecord, b: CrmTaskRecord): number {
  return a.dueDate.localeCompare(b.dueDate) || a.title.localeCompare(b.title);
}

function apiError(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const message = error.error?.message;
    if (typeof message === 'string') return message;
    if (error.status === 401) return 'Your session expired. Sign in again.';
    if (error.status === 403) return 'Your role does not have permission for this action.';
    if (error.status === 0) return 'FlexCRM backend is not reachable. Start it, then try again.';
  }
  return error instanceof Error ? error.message : fallback;
}
