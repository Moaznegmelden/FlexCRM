import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { CampaignApiService, CampaignRecord, CampaignStatus, SaveCampaignRequest } from '../../core/api/campaign-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';

interface CampaignForm {
  name: string;
  channel: string;
  objective: string;
  status: CampaignStatus;
  startDate: string;
  endDate: string;
  budget: number | null;
}

const EMPTY_FORM: CampaignForm = {
  name: '', channel: '', objective: '', status: 'ACTIVE', startDate: '', endDate: '', budget: null
};

@Component({
  selector: 'app-campaigns',
  imports: [FormsModule, DatePipe],
  templateUrl: './campaigns.html',
  styleUrl: './campaigns.scss'
})
export class CampaignsPageComponent {
  private readonly api = inject(CampaignApiService);
  private readonly currentUser = inject(CurrentUserService);
  readonly campaigns = signal<CampaignRecord[]>([]);
  readonly filteredCampaigns = computed(() => {
    const query = this.search().trim().toLowerCase();
    return query ? this.campaigns().filter((item) =>
      [item.name, item.channel, item.objective, item.status].some((value) => value?.toLowerCase().includes(query)))
      : this.campaigns();
  });
  readonly search = signal('');
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly editingId = signal<string | null>(null);
  readonly canManage = computed(() => this.currentUser.user()?.permissions.includes('campaigns.manage') ?? false);
  form: CampaignForm = { ...EMPTY_FORM };

  constructor() { this.load(); }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.list().subscribe({
      next: (items) => { this.campaigns.set(items); this.loading.set(false); },
      error: (err: unknown) => { this.error.set(resolveError(err)); this.loading.set(false); }
    });
  }

  edit(campaign: CampaignRecord): void {
    this.editingId.set(campaign.id);
    this.form = {
      name: campaign.name, channel: campaign.channel ?? '', objective: campaign.objective ?? '',
      status: campaign.status, startDate: campaign.startDate ?? '', endDate: campaign.endDate ?? '', budget: campaign.budget
    };
    this.success.set('');
    this.error.set('');
    document.querySelector('.campaign-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  cancelEdit(form: NgForm): void {
    this.editingId.set(null);
    this.form = { ...EMPTY_FORM };
    form.resetForm(this.form);
  }

  submit(form: NgForm): void {
    if (form.invalid || this.saving() || !this.canManage()) { form.control.markAllAsTouched(); return; }
    this.error.set('');
    this.success.set('');
    this.saving.set(true);
    const request: SaveCampaignRequest = {
      ...this.form,
      name: this.form.name.trim(),
      channel: this.form.channel.trim(),
      objective: this.form.objective.trim(),
      startDate: this.form.startDate || null,
      endDate: this.form.endDate || null
    };
    const editingId = this.editingId();
    const save$ = editingId ? this.api.update(editingId, request) : this.api.create(request);
    save$.subscribe({
      next: (saved) => {
        this.campaigns.update((items) => editingId
          ? items.map((item) => item.id === saved.id ? saved : item)
          : [saved, ...items]);
        this.form = { ...EMPTY_FORM };
        this.editingId.set(null);
        form.resetForm(this.form);
        this.success.set(editingId ? 'Campaign updated.' : 'Campaign created. You can now add leads to it.');
        this.saving.set(false);
      },
      error: (err: unknown) => { this.error.set(resolveError(err)); this.saving.set(false); }
    });
  }
}

function resolveError(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (typeof error.error?.message === 'string') return error.error.message;
    if (error.status === 401) return 'Your session expired. Sign in again to continue.';
    if (error.status === 403) return 'Your role cannot manage campaigns.';
    if (error.status === 0) return 'FlexCRM backend is not reachable. Start it, then try again.';
  }
  return 'Campaigns could not be loaded or saved.';
}
