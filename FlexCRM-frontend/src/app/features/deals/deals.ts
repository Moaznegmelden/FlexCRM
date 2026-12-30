import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import {
  CrmContactRecord, CrmDealActivityRecord, CrmDealRecord, CrmDirectoryApiService,
  DealActivityType, DealPipelineStageRecord, DealStage
} from '../../core/api/crm-directory-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { RelatedTasksComponent } from '../tasks/related-tasks';

interface DealForm {
  contactId: string;
  sourceLeadId: string;
  title: string;
  amount: string;
  currency: string;
  stage: DealStage;
  expectedCloseDate: string;
}

@Component({
  selector: 'app-crm-deals',
  imports: [FormsModule, DatePipe, RelatedTasksComponent],
  templateUrl: './deals.html'
})
export class CrmDealsPageComponent {
  private readonly api = inject(CrmDirectoryApiService);
  private readonly currentUser = inject(CurrentUserService);
  private readonly route = inject(ActivatedRoute);

  readonly user = this.currentUser.user;
  readonly deals = signal<CrmDealRecord[]>([]);
  readonly contacts = signal<CrmContactRecord[]>([]);
  readonly stages = signal<DealPipelineStageRecord[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly search = signal('');
  readonly viewMode = signal<'board' | 'list'>('board');
  readonly draggedDealId = signal<string | null>(null);
  readonly dragTargetStageId = signal<string | null>(null);
  readonly expandedDealId = signal<string | null>(null);
  readonly pendingLostId = signal<string | null>(null);
  readonly returningLead = signal(false);
  readonly lostReason = signal('');
  readonly editingExpectedCloseDateId = signal<string | null>(null);
  readonly expectedCloseDateDraft = signal('');
  readonly activityType = signal<DealActivityType>('CALL');
  readonly activityResult = signal('');
  readonly activityFeedback = signal('');
  readonly activities = signal<CrmDealActivityRecord[]>([]);
  readonly error = signal('');
  readonly success = signal('');
  readonly managingStages = signal(false);
  readonly stageSaving = signal(false);
  readonly newStageLabel = signal('');
  readonly newStageProbability = signal(20);
  readonly editingStageId = signal<string | null>(null);
  readonly editingStageLabel = signal('');
  readonly editingStageProbability = signal(20);
  readonly stageOptions = computed(() => this.stages().filter((stage) => stage.active));

  readonly filteredDeals = computed(() => {
    const query = this.search().trim().toLowerCase();
    const items = this.deals();
    if (!query) return items;
    return items.filter((deal) => [deal.title, deal.contactName, deal.contactEmail, deal.companyName,
      deal.campaignName, deal.status, deal.stageName, deal.closeReason].some((value) => value?.toLowerCase().includes(query)));
  });
  readonly openCount = computed(() => this.deals().filter((deal) => deal.status === 'OPEN').length);
  readonly wonCount = computed(() => this.deals().filter((deal) => deal.status === 'WON').length);
  readonly lostCount = computed(() => this.deals().filter((deal) => deal.status === 'LOST').length);
  readonly filteredOpenDeals = computed(() => this.filteredDeals().filter((deal) => deal.status === 'OPEN'));
  readonly form: DealForm = { contactId: '', sourceLeadId: '', title: '', amount: '', currency: 'EGP', stage: '', expectedCloseDate: '' };

  readonly openDealsByStage = computed(() => {
    const groups = new Map<string, CrmDealRecord[]>();
    for (const stage of this.stageOptions()) groups.set(stage.id, []);
    for (const deal of this.filteredOpenDeals()) groups.get(deal.stage)?.push(deal);
    return groups;
  });

  constructor() {
    this.route.queryParamMap.subscribe((params) => {
      const contactId = params.get('contactId');
      if (contactId) {
        this.form.contactId = contactId;
        this.form.title = this.defaultTitle(contactId);
        this.form.sourceLeadId = this.defaultSourceLeadId(contactId);
      }
    });
    this.loadContacts();
    this.loadStages();
    this.loadDeals();
  }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  loadContacts(): void {
    this.api.listContacts().subscribe({
      next: (contacts) => {
        this.contacts.set(contacts);
        if (this.form.contactId) {
          this.form.title = this.defaultTitle(this.form.contactId);
          this.form.sourceLeadId = this.defaultSourceLeadId(this.form.contactId);
        }
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'Contacts could not be loaded for the deal form.'))
    });
  }

  loadDeals(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.listDeals().subscribe({
      next: (items) => { this.deals.set(items); this.loading.set(false); },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'Deals could not be loaded.')); this.loading.set(false); }
    });
  }

  loadStages(): void {
    this.api.listDealStages().subscribe({
      next: (stages) => {
        this.stages.set(stages);
        if (!this.form.stage || !stages.some((stage) => stage.id === this.form.stage && stage.active)) {
          this.form.stage = stages.find((stage) => stage.active)?.id ?? '';
        }
      },
      error: (failure: unknown) => this.error.set(apiError(failure, 'The sales pipeline stages could not be loaded.'))
    });
  }

  createDeal(form: NgForm): void {
    this.error.set('');
    this.success.set('');
    if (form.invalid || this.saving()) { form.control.markAllAsTouched(); return; }
    this.saving.set(true);
    this.api.createDeal({
      contactId: this.form.contactId,
      sourceLeadId: this.form.sourceLeadId || null,
      title: this.form.title.trim(),
      amount: this.form.amount.trim() ? Number(this.form.amount) : null,
      currency: this.form.currency.trim().toUpperCase() || 'EGP',
      stage: this.form.stage,
      expectedCloseDate: this.form.expectedCloseDate
    }).subscribe({
      next: (deal) => {
        this.deals.update((items) => [deal, ...items]);
        this.success.set(`Deal “${deal.title}” was created for ${deal.contactName}.`);
        this.form.title = '';
        this.form.amount = '';
        this.form.sourceLeadId = '';
        this.form.expectedCloseDate = '';
        this.form.stage = this.stageOptions()[0]?.id ?? '';
        this.saving.set(false);
        form.resetForm({ ...this.form });
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The deal could not be created.')); this.saving.set(false); }
    });
  }

  beginEditExpectedCloseDate(deal: CrmDealRecord): void {
    this.editingExpectedCloseDateId.set(deal.id);
    this.expectedCloseDateDraft.set(deal.expectedCloseDate ?? '');
  }

  cancelEditExpectedCloseDate(): void {
    this.editingExpectedCloseDateId.set(null);
    this.expectedCloseDateDraft.set('');
  }

  saveExpectedCloseDate(deal: CrmDealRecord): void {
    const expectedCloseDate = this.expectedCloseDateDraft();
    if (!expectedCloseDate || this.saving()) return;
    this.saving.set(true);
    this.error.set('');
    this.api.updateDealExpectedCloseDate(deal.id, expectedCloseDate).subscribe({
      next: (updated) => {
        this.replaceDeal(updated);
        this.cancelEditExpectedCloseDate();
        this.saving.set(false);
        this.success.set(`Expected close date for “${updated.title}” was saved.`);
      },
      error: (failure: unknown) => {
        this.error.set(apiError(failure, 'The expected close date could not be updated.'));
        this.saving.set(false);
      }
    });
  }

  isPastExpectedCloseDate(date: string | null): boolean {
    return !!date && date < localDateKey();
  }

  formatExpectedCloseDate(date: string | null): string {
    if (!date) return 'Not set';
    const [year, month, day] = date.split('-').map(Number);
    return new Intl.DateTimeFormat('en', { year: 'numeric', month: 'short', day: 'numeric' })
      .format(new Date(year, month - 1, day, 12));
  }

  changeStage(deal: CrmDealRecord, stage: DealStage): void {
    if (deal.status !== 'OPEN' || deal.stage === stage) return;
    this.api.updateDealStage(deal.id, stage).subscribe({
      next: (updated) => {
        this.replaceDeal(updated);
        this.success.set(`“${deal.title}” moved to ${this.stageLabel(stage)}.`);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The deal stage could not be changed.')); this.loadDeals(); }
    });
  }

  dealsForStage(stageId: string): CrmDealRecord[] {
    return this.openDealsByStage().get(stageId) ?? [];
  }

  beginDealDrag(deal: CrmDealRecord, event: DragEvent): void {
    if (!this.hasPermission('deals.update')) { event.preventDefault(); return; }
    this.draggedDealId.set(deal.id);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
      event.dataTransfer.setData('text/plain', deal.id);
    }
  }

  allowDealDrop(event: DragEvent, stageId: string): void {
    if (!this.hasPermission('deals.update') || !this.draggedDealId()) return;
    event.preventDefault();
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'move';
    this.dragTargetStageId.set(stageId);
  }

  dropDealOnStage(event: DragEvent, stageId: string): void {
    event.preventDefault();
    const dealId = event.dataTransfer?.getData('text/plain') || this.draggedDealId();
    const deal = this.filteredOpenDeals().find((item) => item.id === dealId);
    this.draggedDealId.set(null);
    this.dragTargetStageId.set(null);
    if (deal && deal.stage !== stageId) this.changeStage(deal, stageId);
  }

  clearDealDrag(): void {
    this.draggedDealId.set(null);
    this.dragTargetStageId.set(null);
  }

  stageAmountSummary(stageId: string): string {
    const totals = new Map<string, number>();
    for (const deal of this.dealsForStage(stageId)) {
      if (deal.amount === null) continue;
      totals.set(deal.currency, (totals.get(deal.currency) ?? 0) + deal.amount);
    }
    return [...totals.entries()]
      .map(([currency, amount]) => this.formatCurrency(amount, currency))
      .join(' · ');
  }

  formatCurrency(amount: number, currency: string): string {
    try {
      return new Intl.NumberFormat('en', { style: 'currency', currency, maximumFractionDigits: 0 }).format(amount);
    } catch {
      return `${amount.toLocaleString('en')} ${currency}`;
    }
  }

  markWon(deal: CrmDealRecord): void {
    if (deal.status !== 'OPEN') return;
    this.closeDeal(deal, 'WON', false, '');
  }

  openLostForm(deal: CrmDealRecord): void {
    this.pendingLostId.set(this.pendingLostId() === deal.id ? null : deal.id);
    this.lostReason.set('');
    this.returningLead.set(false);
    this.error.set('');
  }

  openLostFormFromBoard(deal: CrmDealRecord): void {
    this.clearDealDrag();
    this.viewMode.set('list');
    this.openLostForm(deal);
  }

  openActivityFromBoard(deal: CrmDealRecord): void {
    this.clearDealDrag();
    this.viewMode.set('list');
    this.toggleDetails(deal);
  }

  markLost(form: NgForm, deal: CrmDealRecord): void {
    if (form.invalid || this.saving()) { form.control.markAllAsTouched(); return; }
    this.closeDeal(deal, 'LOST', this.returningLead(), this.lostReason().trim());
  }

  private closeDeal(deal: CrmDealRecord, status: 'WON' | 'LOST', returnToLeads: boolean, reason: string): void {
    this.error.set('');
    this.success.set('');
    this.saving.set(true);
    this.api.closeDeal(deal.id, status, returnToLeads, reason).subscribe({
      next: (updated) => {
        this.replaceDeal(updated);
        this.pendingLostId.set(null);
        this.saving.set(false);
        this.success.set(status === 'WON'
          ? `“${deal.title}” is now a Won deal.`
          : returnToLeads
            ? `“${deal.title}” is Lost. Its original Lead was returned to ${deal.campaignName ? 'Previous Campaigns' : 'Cold Calls'}.`
            : `“${deal.title}” is now a Lost deal.`);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The deal result could not be saved.')); this.saving.set(false); }
    });
  }

  toggleDetails(deal: CrmDealRecord): void {
    if (this.expandedDealId() === deal.id) {
      this.expandedDealId.set(null);
      this.activities.set([]);
      return;
    }
    this.expandedDealId.set(deal.id);
    this.activities.set([]);
    this.api.dealActivities(deal.id).subscribe({
      next: (items) => this.activities.set(items),
      error: (failure: unknown) => this.error.set(apiError(failure, 'Deal activity could not be loaded.'))
    });
  }

  logActivity(form: NgForm, deal: CrmDealRecord): void {
    if (form.invalid || this.saving()) { form.control.markAllAsTouched(); return; }
    this.saving.set(true);
    this.api.logDealActivity(deal.id, {
      activityType: this.activityType(),
      result: this.activityResult().trim() || null,
      feedback: this.activityFeedback().trim()
    }).subscribe({
      next: (activity) => {
        if (this.expandedDealId() === deal.id) this.activities.update((items) => [activity, ...items]);
        this.activityFeedback.set('');
        this.activityResult.set('');
        this.success.set('Deal activity saved.');
        this.saving.set(false);
        form.resetForm();
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'Deal activity could not be saved.')); this.saving.set(false); }
    });
  }

  stageLabel(stage: DealStage): string {
    return this.stages().find((item) => item.id === stage)?.label ?? 'Inactive stage';
  }

  stagePosition(stage: DealPipelineStageRecord): number {
    return this.stageOptions().findIndex((item) => item.id === stage.id);
  }

  toggleStageManager(): void {
    this.managingStages.update((open) => !open);
    this.editingStageId.set(null);
  }

  createStage(form: NgForm): void {
    if (form.invalid || this.stageSaving()) { form.control.markAllAsTouched(); return; }
    this.stageSaving.set(true);
    this.api.createDealStage({ label: this.newStageLabel().trim(), probability: this.newStageProbability() }).subscribe({
      next: (stage) => {
        this.stages.update((items) => [...items, stage].sort((a, b) => a.sortOrder - b.sortOrder));
        if (!this.form.stage) this.form.stage = stage.id;
        this.newStageLabel.set('');
        this.newStageProbability.set(20);
        this.stageSaving.set(false);
        this.success.set(`Pipeline stage “${stage.label}” added.`);
        form.resetForm();
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The pipeline stage could not be added.')); this.stageSaving.set(false); }
    });
  }

  beginEditStage(stage: DealPipelineStageRecord): void {
    this.editingStageId.set(stage.id);
    this.editingStageLabel.set(stage.label);
    this.editingStageProbability.set(stage.probability);
  }

  cancelEditStage(): void { this.editingStageId.set(null); }

  saveStage(stage: DealPipelineStageRecord): void {
    const label = this.editingStageLabel().trim();
    const probability = this.editingStageProbability();
    if (!label || label.length > 100 || probability < 0 || probability > 100 || this.stageSaving()) return;
    this.stageSaving.set(true);
    this.api.updateDealPipelineStage(stage.id, { label, probability }).subscribe({
      next: (updated) => {
        this.stages.update((items) => items.map((item) => item.id === updated.id ? updated : item));
        this.editingStageId.set(null);
        this.stageSaving.set(false);
        this.success.set(`Pipeline stage “${updated.label}” updated.`);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The pipeline stage could not be updated.')); this.stageSaving.set(false); }
    });
  }

  moveStage(stage: DealPipelineStageRecord, direction: -1 | 1): void {
    const active = this.stageOptions().slice();
    const index = active.findIndex((item) => item.id === stage.id);
    const destination = index + direction;
    if (index < 0 || destination < 0 || destination >= active.length || this.stageSaving()) return;
    [active[index], active[destination]] = [active[destination], active[index]];
    this.stageSaving.set(true);
    this.api.reorderDealStages(active.map((item) => item.id)).subscribe({
      next: (ordered) => {
        const inactive = this.stages().filter((item) => !item.active);
        this.stages.set([...ordered, ...inactive]);
        this.stageSaving.set(false);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The pipeline order could not be saved.')); this.stageSaving.set(false); }
    });
  }

  toggleStageActive(stage: DealPipelineStageRecord): void {
    if (this.stageSaving()) return;
    this.stageSaving.set(true);
    this.api.setDealStageActive(stage.id, !stage.active).subscribe({
      next: (updated) => {
        this.stages.update((items) => items.map((item) => item.id === updated.id ? updated : item)
          .sort((a, b) => a.sortOrder - b.sortOrder));
        if (this.form.stage === stage.id && !updated.active) this.form.stage = this.stageOptions()[0]?.id ?? '';
        this.stageSaving.set(false);
        this.success.set(updated.active ? `Stage “${updated.label}” restored.` : `Stage “${updated.label}” deactivated.`);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'The pipeline stage status could not be changed.')); this.stageSaving.set(false); }
    });
  }

  activityLabel(activity: CrmDealActivityRecord): string {
    return activity.result === 'STAGE_CHANGE' ? 'Stage change' : activity.activityType.replaceAll('_', ' ').toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
  }

  defaultTitle(contactId: string): string {
    const contact = this.contacts().find((item) => item.id === contactId);
    return contact ? `${contact.firstName} ${contact.lastName} opportunity` : '';
  }

  defaultSourceLeadId(contactId: string): string {
    return this.contacts().find((contact) => contact.id === contactId)?.sourceLeadId ?? '';
  }

  selectedContactSourceLeads(): CrmContactRecord['sourceLeads'] {
    return this.contacts().find((contact) => contact.id === this.form.contactId)?.sourceLeads ?? [];
  }

  onContactChange(contactId: string): void {
    this.form.title = this.defaultTitle(contactId);
    this.form.sourceLeadId = this.defaultSourceLeadId(contactId);
  }

  private replaceDeal(updated: CrmDealRecord): void {
    this.deals.update((items) => items.map((item) => item.id === updated.id ? updated : item));
  }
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

function localDateKey(): string {
  const date = new Date();
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0') + '-' + String(date.getDate()).padStart(2, '0');
}
