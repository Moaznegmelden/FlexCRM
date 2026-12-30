import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { CampaignApiService, CampaignRecord } from '../../core/api/campaign-api.service';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { RelatedTasksComponent } from '../tasks/related-tasks';
import {
  CreateLeadRequest, LeadActivityRecord, LeadActivityType, LeadApiService,
  ConvertLeadToContactRequest, LeadConversionOptions, LeadQueueBucket, LeadWorkCycleHistoryRecord, LeadWorkCycleRecord
} from '../../core/api/lead-api.service';

interface LeadFormModel extends Omit<CreateLeadRequest, 'email' | 'campaignName'> { email: string; }

const EMPTY_LEAD: LeadFormModel = {
  firstName: '', lastName: '', email: '', companyName: '', phone: '', source: '',
  leadType: 'FRESH', campaignId: null
};

@Component({
  selector: 'app-leads',
  imports: [FormsModule, DatePipe, RelatedTasksComponent],
  templateUrl: './leads.html',
  styleUrls: ['./leads.scss', './leads-workflow.scss']
})
export class LeadsPageComponent {
  private readonly leadApi = inject(LeadApiService);
  private readonly campaignApi = inject(CampaignApiService);
  private readonly currentUser = inject(CurrentUserService);

  readonly user = this.currentUser.user;
  readonly cycles = signal<LeadWorkCycleRecord[]>([]);
  readonly campaigns = signal<CampaignRecord[]>([]);
  readonly history = signal<LeadWorkCycleHistoryRecord[]>([]);
  readonly historyLoading = signal(false);
  readonly loading = signal(true);
  readonly submitting = signal(false);
  readonly importing = signal(false);
  readonly savingAction = signal(false);
  readonly searchTerm = signal('');
  readonly errorMessage = signal('');
  readonly successMessage = signal('');
  readonly activeBucket = signal<LeadQueueBucket>('FRESH_LEADS');
  readonly selectedCycleId = signal<string | null>(null);
  readonly activityType = signal<LeadActivityType>('CALL');
  readonly activityResult = signal('CONNECTED');
  readonly activityFeedback = signal('');
  readonly convertingLeadId = signal<string | null>(null);
  readonly conversionLeadId = signal<string | null>(null);
  readonly conversionOptions = signal<LeadConversionOptions | null>(null);
  readonly conversionContactChoice = signal<string | null>(null);
  readonly conversionCompanyChoice = signal<string | null>(null);
  readonly conversionCreateNewCompany = signal(false);
  readonly disqualifyingCycleId = signal<string | null>(null);
  readonly disqualifyingLeadId = signal<string | null>(null);
  readonly disqualifyReason = signal('');

  readonly filteredCycles = computed(() => {
    const query = this.searchTerm().trim().toLowerCase();
    if (!query) return this.cycles();
    return this.cycles().filter((cycle) =>
      [cycle.firstName, cycle.lastName, cycle.email, cycle.companyName, cycle.phone, cycle.source,
        cycle.campaignName, cycle.latestFeedback, cycle.latestActionResult, cycle.outcome]
        .some((value) => value?.toLowerCase().includes(query))
    );
  });

  form: LeadFormModel = { ...EMPTY_LEAD };

  constructor() {
    this.loadLeads();
    if (this.hasPermission('campaigns.read')) this.loadCampaigns();
  }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  selectBucket(bucket: LeadQueueBucket): void {
    this.activeBucket.set(bucket);
    this.selectedCycleId.set(null);
    this.history.set([]);
    this.historyLoading.set(false);
    this.disqualifyingCycleId.set(null);
    this.disqualifyReason.set('');
    this.loadLeads();
  }

  loadLeads(): void {
    this.loading.set(true);
    this.errorMessage.set('');
    this.leadApi.workCycles(this.activeBucket()).subscribe({
      next: (cycles) => { this.cycles.set(cycles); this.loading.set(false); },
      error: (error: unknown) => { this.errorMessage.set(resolveLeadError(error, 'Leads could not be loaded.')); this.loading.set(false); }
    });
  }

  loadCampaigns(): void {
    this.campaignApi.list().subscribe({
      next: (campaigns) => this.campaigns.set(campaigns.filter((campaign) => campaign.status === 'ACTIVE' || campaign.status === 'DRAFT')),
      error: () => this.campaigns.set([])
    });
  }

  submit(form: NgForm): void {
    this.errorMessage.set('');
    this.successMessage.set('');
    if (form.invalid || this.submitting() || !this.hasPermission('leads.create')) {
      form.control.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.leadApi.create({ ...this.form, email: this.form.email.trim() || null }).subscribe({
      next: () => {
        this.form = { ...EMPTY_LEAD };
        form.resetForm(this.form);
        this.successMessage.set('Lead added to the selected work queue.');
        this.submitting.set(false);
        this.loadLeads();
      },
      error: (error: unknown) => { this.errorMessage.set(resolveLeadError(error, 'Lead could not be saved.')); this.submitting.set(false); }
    });
  }

  onImportSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    this.errorMessage.set('');
    this.successMessage.set('');
    if (!this.hasPermission('data.import-export') || !this.hasPermission('leads.create')) {
      this.errorMessage.set('Your role needs both import/export and lead creation access.');
      return;
    }
    this.importing.set(true);
    file.text().then((text) => {
      const requests = parseLeadCsv(text);
      this.leadApi.import(requests).subscribe({
        next: (created) => {
          this.successMessage.set(`${created.length} ${created.length === 1 ? 'lead was' : 'leads were'} imported.`);
          this.loadLeads();
          this.importing.set(false);
        },
        error: (error: unknown) => { this.errorMessage.set(resolveLeadError(error, 'The CSV file could not be imported.')); this.importing.set(false); }
      });
    }).catch((error: unknown) => {
      this.errorMessage.set(resolveLeadError(error, 'The CSV file could not be read.'));
      this.importing.set(false);
    });
  }

  downloadTemplate(): void {
    const content = '\uFEFFFirst name,Last name,Email,Company,Phone,Source,Lead type,Campaign\r\n';
    downloadCsv('flexcrm-leads-template.csv', content);
  }

  exportLeads(): void {
    const header = ['First name', 'Last name', 'Email', 'Company', 'Phone', 'Source', 'Lead type', 'Campaign', 'Previous action', 'Feedback', 'Started'];
    const lines = this.filteredCycles().map((cycle) => [
      cycle.firstName, cycle.lastName, cycle.email ?? '', cycle.companyName ?? '', cycle.phone ?? '', cycle.source ?? '',
      cycle.leadType, cycle.campaignName ?? '', cycle.latestActionType ?? '', cycle.latestFeedback ?? '', cycle.startedAt
    ].map(escapeCsv).join(','));
    downloadCsv('flexcrm-leads.csv', `\uFEFF${header.map(escapeCsv).join(',')}\r\n${lines.join('\r\n')}`);
  }

  toggleActivities(cycle: LeadWorkCycleRecord): void {
    if (this.selectedCycleId() === cycle.id) {
      this.selectedCycleId.set(null);
      this.history.set([]);
      this.historyLoading.set(false);
      return;
    }
    this.selectedCycleId.set(cycle.id);
    this.history.set([]);
    this.historyLoading.set(true);
    this.leadApi.history(cycle.leadId).subscribe({
      next: (items) => { this.history.set(items); this.historyLoading.set(false); },
      error: (error: unknown) => {
        this.errorMessage.set(resolveLeadError(error, 'The lead activity history could not be loaded.'));
        this.historyLoading.set(false);
      }
    });
  }

  logActivity(form: NgForm, cycle: LeadWorkCycleRecord): void {
    if (form.invalid || this.savingAction()) { form.control.markAllAsTouched(); return; }
    this.savingAction.set(true);
    this.leadApi.logActivity(cycle.id, {
      activityType: this.activityType(), result: this.activityResult(), feedback: this.activityFeedback().trim()
    }).subscribe({
      next: (activity) => {
        this.history.update((cycles) => cycles.map((item) => item.id === cycle.id
          ? { ...item, activities: [activity, ...item.activities] }
          : item));
        this.activityFeedback.set('');
        this.savingAction.set(false);
        this.successMessage.set('Activity saved. The lead stays in this queue until you choose Convert to Contact.');
        this.loadLeads();
      },
      error: (error: unknown) => { this.errorMessage.set(resolveLeadError(error, 'The action could not be saved.')); this.savingAction.set(false); }
    });
  }

  prepareConversion(cycle: LeadWorkCycleRecord): void {
    if (!this.hasPermission('leads.update') || !this.hasPermission('contacts.create') || !this.hasPermission('contacts.read') || this.convertingLeadId()) return;
    if (this.conversionLeadId() === cycle.leadId) {
      this.cancelConversion();
      return;
    }
    this.errorMessage.set('');
    this.successMessage.set('');
    if (this.selectedCycleId() !== cycle.id) this.toggleActivities(cycle);
    this.convertingLeadId.set(cycle.leadId);
    this.conversionLeadId.set(cycle.leadId);
    this.conversionOptions.set(null);
    this.conversionContactChoice.set(null);
    this.conversionCompanyChoice.set(null);
    this.conversionCreateNewCompany.set(false);
    this.leadApi.conversionOptions(cycle.leadId).subscribe({
      next: (options) => {
        this.conversionOptions.set(options);
        this.conversionContactChoice.set(options.contactMatches.length === 0 ? 'NEW' : null);
        const hasCompany = !!cycle.companyName?.trim();
        const companyChoice = options.companyMatches.length === 1
          ? options.companyMatches[0].id
          : options.companyMatches.length === 0 && hasCompany
            ? this.hasPermission('companies.create') ? 'NEW' : 'NONE'
            : null;
        this.conversionCompanyChoice.set(companyChoice);
        this.conversionCreateNewCompany.set(companyChoice === 'NEW');
        this.convertingLeadId.set(null);
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveLeadError(error, 'Possible matching Contacts could not be checked.'));
        this.convertingLeadId.set(null);
      }
    });
  }

  cancelConversion(): void {
    this.conversionLeadId.set(null);
    this.conversionOptions.set(null);
    this.conversionContactChoice.set(null);
    this.conversionCompanyChoice.set(null);
    this.conversionCreateNewCompany.set(false);
  }

  selectedConversionContact() {
    const id = this.conversionContactChoice();
    return this.conversionOptions()?.contactMatches.find((contact) => contact.id === id) ?? null;
  }

  confirmConversion(cycle: LeadWorkCycleRecord): void {
    if (!this.hasPermission('leads.update') || !this.hasPermission('contacts.create') || !this.conversionOptions()) return;
    const contactChoice = this.conversionContactChoice();
    if (!contactChoice) {
      this.errorMessage.set('Choose an existing Contact or create a new Contact to continue.');
      return;
    }
    if (cycle.companyName?.trim() && !this.selectedConversionContact()?.companyId && !this.conversionCompanyChoice()) {
      this.errorMessage.set('Choose the matching company or create a new company.');
      return;
    }
    const companyChoice = this.conversionCompanyChoice();
    const linkedCompanyId = this.selectedConversionContact()?.companyId ?? null;
    const request: ConvertLeadToContactRequest = {
      existingContactId: contactChoice === 'NEW' ? null : contactChoice,
      createNewContact: contactChoice === 'NEW',
      existingCompanyId: linkedCompanyId
        ?? (companyChoice && companyChoice !== 'NEW' && companyChoice !== 'NONE' ? companyChoice : null),
      createNewCompany: !linkedCompanyId && companyChoice === 'NEW',
      skipCompany: !linkedCompanyId && companyChoice === 'NONE'
    };
    this.errorMessage.set('');
    this.successMessage.set('');
    this.convertingLeadId.set(cycle.leadId);
    this.leadApi.convertToContact(cycle.leadId, request).subscribe({
      next: () => {
        const destination = request.existingContactId ? 'matched to the existing Contact' : 'converted into a new Contact';
        this.successMessage.set(`${cycle.firstName} ${cycle.lastName} was ${destination}. Lead source and activity history are preserved.`);
        this.convertingLeadId.set(null);
        this.cancelConversion();
        this.selectedCycleId.set(null);
        this.history.set([]);
        this.historyLoading.set(false);
        this.loadLeads();
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveLeadError(error, 'The lead could not be converted to a Contact.'));
        this.convertingLeadId.set(null);
      }
    });
  }

  toggleDisqualify(cycle: LeadWorkCycleRecord): void {
    if (this.disqualifyingCycleId() === cycle.id) {
      this.disqualifyingCycleId.set(null);
      this.disqualifyReason.set('');
      return;
    }
    this.disqualifyingCycleId.set(cycle.id);
    this.disqualifyReason.set('');
    if (this.selectedCycleId() !== cycle.id) this.toggleActivities(cycle);
  }

  disqualify(cycle: LeadWorkCycleRecord): void {
    const reason = this.disqualifyReason().trim();
    if (!reason || this.disqualifyingLeadId()) return;
    this.errorMessage.set('');
    this.successMessage.set('');
    this.disqualifyingLeadId.set(cycle.leadId);
    this.leadApi.disqualify(cycle.id, reason).subscribe({
      next: () => {
        this.successMessage.set(`${cycle.firstName} ${cycle.lastName} was disqualified and moved to Disqualified Leads. The reason and history were saved.`);
        this.disqualifyingLeadId.set(null);
        this.disqualifyingCycleId.set(null);
        this.disqualifyReason.set('');
        this.selectedCycleId.set(null);
        this.history.set([]);
        this.historyLoading.set(false);
        this.loadLeads();
      },
      error: (error: unknown) => {
        this.errorMessage.set(resolveLeadError(error, 'The Lead could not be disqualified.'));
        this.disqualifyingLeadId.set(null);
      }
    });
  }

  bucketTitle(): string {
    switch (this.activeBucket()) {
      case 'FRESH_LEADS': return 'Fresh Leads';
      case 'COLD_CALLS': return 'Cold Calls';
      case 'PREVIOUS_CAMPAIGNS': return 'Previous Campaigns';
      case 'DISQUALIFIED': return 'Disqualified Leads';
    }
  }

  historyActionCount(): number {
    return this.history().reduce((total, cycle) => total + cycle.activities.length, 0);
  }

  outcomeLabel(outcome: LeadWorkCycleHistoryRecord['outcome']): string {
    if (!outcome) return 'In progress';
    return ({ WON_DEAL: 'Won deal', LOST_DEAL: 'Lost deal', QUALIFIED: 'Qualified',
      NOT_INTERESTED: 'Not interested', DISQUALIFIED: 'Disqualified', NO_RESPONSE: 'No response' } as const)[outcome];
  }

  actionLabel(action: string | null, result: string | null = null): string {
    if (!action) return 'No action logged';
    if (action === 'OUTCOME') return result === 'DISQUALIFIED' ? 'Disqualified' : 'Closed outcome';
    return action.replaceAll('_', ' ').toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
  }

  actionResultLabel(result: string): string {
    return result.replaceAll('_', ' ').toLowerCase().replace(/^./, (letter) => letter.toUpperCase());
  }

}

function parseLeadCsv(text: string): CreateLeadRequest[] {
  const delimiter = detectDelimiter(text);
  const rows = parseCsvRows(text.replace(/^\uFEFF/, ''), delimiter);
  if (rows.length < 2) throw new Error('Add at least one lead row below the header.');
  const headers = rows[0].map((header) => normalizeHeader(header));
  const indexes = {
    firstName: headerIndex(headers, ['firstname', 'givenname']),
    lastName: headerIndex(headers, ['lastname', 'familyname', 'surname']),
    email: headerIndex(headers, ['email', 'workemail']),
    companyName: headerIndex(headers, ['company', 'companyname', 'organization']),
    phone: headerIndex(headers, ['phone', 'telephone', 'mobile']),
    source: headerIndex(headers, ['source', 'leadsource']),
    leadType: headerIndex(headers, ['leadtype', 'type']),
    campaignName: headerIndex(headers, ['campaign', 'campaignname'])
  };
  if (indexes.firstName < 0 || indexes.lastName < 0) {
    throw new Error('The CSV needs First name and Last name columns. Download the template to see the expected columns.');
  }
  const records: CreateLeadRequest[] = [];
  for (let rowIndex = 1; rowIndex < rows.length; rowIndex++) {
    const row = rows[rowIndex];
    if (row.every((cell) => !cell.trim())) continue;
    const firstName = readCell(row, indexes.firstName);
    const lastName = readCell(row, indexes.lastName);
    if (!firstName || !lastName) throw new Error(`Row ${rowIndex + 1} needs both a first name and a last name.`);
    if (firstName.length > 100 || lastName.length > 100) throw new Error(`Row ${rowIndex + 1} has a name longer than 100 characters.`);
    const email = readCell(row, indexes.email);
    if (email && (!/^\S+@\S+\.\S+$/.test(email) || email.length > 254)) throw new Error(`Row ${rowIndex + 1} has an invalid email address.`);
    const requestedType = readCell(row, indexes.leadType).replace(/[\s-]/g, '_').toUpperCase();
    if (requestedType && !['FRESH', 'FRESH_LEAD', 'COLD_CALL', 'COLD_CALLS'].includes(requestedType)) {
      throw new Error(`Row ${rowIndex + 1} has an invalid Lead type. Use Fresh Lead or Cold Call.`);
    }
    records.push({
      firstName, lastName, email: email || null,
      companyName: limitedCell(row, indexes.companyName, 200, 'company', rowIndex),
      phone: limitedCell(row, indexes.phone, 40, 'phone', rowIndex),
      source: limitedCell(row, indexes.source, 100, 'source', rowIndex),
      leadType: requestedType.startsWith('COLD') ? 'COLD_CALL' : 'FRESH',
      campaignId: null,
      campaignName: limitedCell(row, indexes.campaignName, 160, 'campaign', rowIndex) || null
    });
    if (records.length > 500) throw new Error('Import up to 500 leads per CSV file. Split larger files into smaller batches.');
  }
  if (records.length === 0) throw new Error('The CSV does not contain any lead rows.');
  return records;
}

function detectDelimiter(text: string): string {
  const firstLine = text.replace(/^\uFEFF/, '').split(/\r?\n/, 1)[0] ?? '';
  return [',', ';', '\t'].reduce((best, candidate) => countOutsideQuotes(firstLine, candidate) > countOutsideQuotes(firstLine, best) ? candidate : best, ',');
}
function countOutsideQuotes(line: string, delimiter: string): number {
  let count = 0; let quoted = false;
  for (let i = 0; i < line.length; i++) {
    if (line[i] === '"' && line[i + 1] === '"' && quoted) i++;
    else if (line[i] === '"') quoted = !quoted;
    else if (line[i] === delimiter && !quoted) count++;
  }
  return count;
}
function parseCsvRows(text: string, delimiter: string): string[][] {
  const rows: string[][] = []; let row: string[] = []; let field = ''; let quoted = false;
  for (let i = 0; i < text.length; i++) {
    const char = text[i];
    if (char === '"') { if (quoted && text[i + 1] === '"') { field += '"'; i++; } else quoted = !quoted; }
    else if (char === delimiter && !quoted) { row.push(field); field = ''; }
    else if ((char === '\n' || char === '\r') && !quoted) { if (char === '\r' && text[i + 1] === '\n') i++; row.push(field); rows.push(row); row = []; field = ''; }
    else field += char;
  }
  if (quoted) throw new Error('A quoted cell is not closed. Check the CSV formatting.');
  if (field.length || row.length) { row.push(field); rows.push(row); }
  return rows;
}
function normalizeHeader(header: string): string { return header.trim().replace(/^\uFEFF/, '').toLowerCase().replace(/[\s_-]/g, ''); }
function headerIndex(headers: string[], accepted: string[]): number { return headers.findIndex((header) => accepted.includes(header)); }
function readCell(row: string[], index: number): string { return index < 0 ? '' : (row[index] ?? '').trim(); }
function limitedCell(row: string[], index: number, limit: number, field: string, rowIndex: number): string {
  const value = readCell(row, index);
  if (value.length > limit) throw new Error(`Row ${rowIndex + 1} has a ${field} value longer than ${limit} characters.`);
  return value;
}
function escapeCsv(value: string): string { return `"${value.replace(/"/g, '""')}"`; }
function downloadCsv(fileName: string, content: string): void {
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' }); const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a'); anchor.href = url; anchor.download = fileName; anchor.click();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
function resolveLeadError(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    const apiMessage = error.error?.message;
    if (typeof apiMessage === 'string' && apiMessage.length > 0) return apiMessage;
    if (error.status === 401) return 'Your session expired. Sign in again to continue.';
    if (error.status === 403) return 'Your role does not have permission for this action.';
    if (error.status === 0) return 'FlexCRM backend is not reachable. Start it, then try again.';
  }
  if (error instanceof Error) return error.message;
  return fallback;
}
