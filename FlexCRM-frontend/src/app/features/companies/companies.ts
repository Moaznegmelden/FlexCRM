import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { CurrentUserService } from '../../core/auth/current-user.service';
import { CrmCompanyRecord, CrmDirectoryApiService, SaveCrmCompanyRequest } from '../../core/api/crm-directory-api.service';

interface CompanyForm extends SaveCrmCompanyRequest { email: string; }

@Component({
  selector: 'app-crm-companies',
  imports: [FormsModule, DatePipe],
  templateUrl: './companies.html'
})
export class CrmCompaniesPageComponent {
  private readonly api = inject(CrmDirectoryApiService);
  private readonly currentUser = inject(CurrentUserService);
  readonly user = this.currentUser.user;
  readonly companies = signal<CrmCompanyRecord[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly search = signal('');
  readonly editingId = signal<string | null>(null);
  readonly error = signal('');
  readonly success = signal('');
  readonly filteredCompanies = computed(() => {
    const query = this.search().trim().toLowerCase();
    if (!query) return this.companies();
    return this.companies().filter((company) =>
      [company.name, company.industry, company.email, company.phone, company.city, company.country]
        .some((value) => value?.toLowerCase().includes(query))
    );
  });

  form: CompanyForm = emptyCompanyForm();

  constructor() { this.load(); }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  location(company: CrmCompanyRecord): string {
    return [company.city, company.country].filter((part): part is string => !!part).join(', ') || '—';
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.listCompanies().subscribe({
      next: (items) => { this.companies.set(items); this.loading.set(false); },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'Companies could not be loaded.')); this.loading.set(false); }
    });
  }

  edit(company: CrmCompanyRecord): void {
    this.editingId.set(company.id);
    this.form = { name: company.name, industry: company.industry ?? '', website: company.website ?? '', email: company.email ?? '', phone: company.phone ?? '', city: company.city ?? '', country: company.country ?? '' };
    this.error.set(''); this.success.set('');
  }

  cancel(form?: NgForm): void {
    this.editingId.set(null); this.form = emptyCompanyForm(); form?.resetForm(this.form);
  }

  submit(form: NgForm): void {
    this.error.set(''); this.success.set('');
    if (form.invalid || this.saving()) { form.control.markAllAsTouched(); return; }
    this.saving.set(true);
    const request: SaveCrmCompanyRequest = {
      ...this.form,
      name: this.form.name.trim(),
      industry: optional(this.form.industry), website: optional(this.form.website),
      email: optional(this.form.email)?.toLowerCase() ?? null, phone: optional(this.form.phone),
      city: optional(this.form.city), country: optional(this.form.country)
    };
    const id = this.editingId();
    const operation = id ? this.api.updateCompany(id, request) : this.api.createCompany(request);
    operation.subscribe({
      next: (company) => {
        this.companies.update((items) => id ? items.map((item) => item.id === id ? company : item).sort(byName) : [...items, company].sort(byName));
        this.success.set(id ? 'Company updated.' : 'Company added to this workspace.');
        this.cancel(form); this.saving.set(false);
      },
      error: (failure: unknown) => { this.error.set(apiError(failure, 'Company could not be saved.')); this.saving.set(false); }
    });
  }

  remove(company: CrmCompanyRecord): void {
    if (!window.confirm(`Delete ${company.name}? Linked contacts will remain in this workspace without a company.`)) return;
    this.error.set(''); this.success.set('');
    this.api.deleteCompany(company.id).subscribe({
      next: () => { this.companies.update((items) => items.filter((item) => item.id !== company.id)); this.success.set('Company deleted. Linked contacts were kept.'); },
      error: (failure: unknown) => this.error.set(apiError(failure, 'Company could not be deleted.'))
    });
  }
}

function emptyCompanyForm(): CompanyForm { return { name: '', industry: '', website: '', email: '', phone: '', city: '', country: '' }; }
function optional(value: string | null): string | null { return value?.trim() || null; }
function byName(a: CrmCompanyRecord, b: CrmCompanyRecord): number { return a.name.localeCompare(b.name); }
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
