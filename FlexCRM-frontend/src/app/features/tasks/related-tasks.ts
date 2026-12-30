import { HttpErrorResponse } from '@angular/common/http';
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import {
  CrmTaskApiService, CrmTaskAssignee, CrmTaskPriority, CrmTaskRecord,
  CrmTaskStatus, CrmTaskTargetType, SaveCrmTaskRequest
} from '../../core/api/crm-task-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

@Component({
  selector: 'app-related-tasks',
  imports: [FormsModule],
  templateUrl: './related-tasks.html',
  styleUrl: './related-tasks.scss'
})
export class RelatedTasksComponent implements OnInit {
  @Input({ required: true }) targetType!: CrmTaskTargetType;
  @Input({ required: true }) targetId!: string;
  @Input() canReadTasks = false;
  @Input() canCreateTasks = false;
  @Input() canUpdateTasks = false;

  private readonly api = inject(CrmTaskApiService);
  private readonly currentUser = inject(CurrentUserService);

  readonly tasks = signal<CrmTaskRecord[]>([]);
  readonly assignees = signal<CrmTaskAssignee[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly form = {
    title: '',
    description: '',
    dueDate: localDateKey(),
    priority: 'NORMAL' as CrmTaskPriority,
    assignedToUserId: ''
  };

  ngOnInit(): void {
    if (this.canReadTasks) this.load();
    if (this.canCreateTasks) this.loadAssignees();
  }

  load(): void {
    if (!this.canReadTasks) return;
    this.loading.set(true);
    this.error.set('');
    this.api.related(this.targetType, this.targetId).subscribe({
      next: (items) => { this.tasks.set(items); this.loading.set(false); },
      error: (failure: unknown) => {
        this.error.set(apiError(failure, 'Tasks for this record could not be loaded.'));
        this.loading.set(false);
      }
    });
  }

  submit(form: NgForm): void {
    this.error.set('');
    this.success.set('');
    if (form.invalid || this.saving() || !this.canCreateTasks) {
      form.control.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const request: SaveCrmTaskRequest = {
      title: this.form.title.trim(),
      description: optional(this.form.description),
      dueDate: this.form.dueDate,
      priority: this.form.priority,
      assignedToUserId: this.form.assignedToUserId,
      targetType: this.targetType,
      targetId: this.targetId
    };
    this.api.create(request).subscribe({
      next: (created) => {
        if (this.canReadTasks) this.tasks.update((items) => [...items, created].sort(byDueDate));
        this.form.title = '';
        this.form.description = '';
        this.success.set('Task scheduled for this record.');
        this.saving.set(false);
        form.resetForm(this.form);
      },
      error: (failure: unknown) => {
        this.error.set(apiError(failure, 'Task could not be scheduled.'));
        this.saving.set(false);
      }
    });
  }

  changeStatus(task: CrmTaskRecord, status: CrmTaskStatus): void {
    this.api.updateStatus(task.id, status).subscribe({
      next: (updated) => {
        this.tasks.update((items) => items.map((item) => item.id === updated.id ? updated : item).sort(byDueDate));
        this.success.set(status === 'COMPLETED' ? 'Task marked completed.' : 'Task status updated.');
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'Task status could not be changed.'))
    });
  }

  private loadAssignees(): void {
    this.api.assignees().subscribe({
      next: (items) => {
        this.assignees.set(items);
        const currentId = this.currentUser.user()?.userId;
        this.form.assignedToUserId = items.some((item) => item.id === currentId)
          ? currentId!
          : items[0]?.id ?? '';
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'Workspace employees could not be loaded.'))
    });
  }
}

function localDateKey(): string {
  const date = new Date();
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
}

function optional(value: string): string | null {
  return value.trim() || null;
}

function byDueDate(a: CrmTaskRecord, b: CrmTaskRecord): number {
  return a.dueDate.localeCompare(b.dueDate) || a.title.localeCompare(b.title);
}

function apiError(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const message = error.error?.message;
    if (typeof message === 'string') return message;
    if (error.status === 401) return 'Your session expired. Sign in again.';
    if (error.status === 403) return 'Your role does not have permission for this task action.';
  }
  return fallback;
}
