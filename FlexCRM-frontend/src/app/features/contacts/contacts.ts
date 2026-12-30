import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { CurrentUserService } from '../../core/auth/current-user.service';
import {
  CrmCompanyRecord,
  CrmContactRecord,
  CrmDirectoryApiService,
  SaveCrmContactRequest
} from '../../core/api/crm-directory-api.service';
import { LeadApiService, LeadWorkCycleHistoryRecord } from '../../core/api/lead-api.service';
import { RelatedTasksComponent } from '../tasks/related-tasks';

interface ContactForm extends SaveCrmContactRequest {
  email: string;
}

interface SourceLeadHistory {
  leadId: string;
  leadName: string;
  cycles: LeadWorkCycleHistoryRecord[];
}

@Component({
  selector: 'app-crm-contacts',
  imports: [FormsModule, DatePipe, RouterLink, RelatedTasksComponent],
  templateUrl: './contacts.html'
})
export class CrmContactsPageComponent {
  private readonly api = inject(CrmDirectoryApiService);
  private readonly currentUser = inject(CurrentUserService);
  private readonly leadApi = inject(LeadApiService);

  readonly user = this.currentUser.user;

  readonly contacts = signal<CrmContactRecord[]>([]);
  readonly companies = signal<CrmCompanyRecord[]>([]);

  readonly loading = signal(true);
  readonly saving = signal(false);

  readonly search = signal('');

  readonly editingId = signal<string | null>(null);

  readonly error = signal('');
  readonly success = signal('');

  readonly sourceHistoryContactId = signal<string | null>(null);
  readonly tasksContactId = signal<string | null>(null);

  readonly sourceHistory = signal<SourceLeadHistory[]>([]);
  readonly sourceHistoryLoading = signal(false);

  // Separate forms: one for creating and another for inline editing.
  form: ContactForm = emptyContactForm();
  editForm: ContactForm = emptyContactForm();

  readonly filteredContacts = computed(() => {
    const query = this.search().trim().toLowerCase();

    if (!query) return this.contacts();

    return this.contacts().filter((contact) =>
      [
        contact.firstName,
        contact.lastName,
        contact.jobTitle,
        contact.email,
        contact.phone,
        contact.companyName,
        contact.source
      ].some((value) => value?.toLowerCase().includes(query))
    );
  });

  constructor() {
    this.load();
  }

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  toggleTasks(contact: CrmContactRecord): void {
    this.tasksContactId.update((id) =>
      id === contact.id ? null : contact.id
    );
  }

  toggleSourceHistory(contact: CrmContactRecord): void {
    const leads = contact.sourceLeads?.length
      ? contact.sourceLeads
      : (
          contact.sourceLeadIds?.length
            ? contact.sourceLeadIds
            : contact.sourceLeadId
              ? [contact.sourceLeadId]
              : []
        ).map((id) => ({
          id,
          name: `Lead ${id.slice(0, 8)}`
        }));

    if (leads.length === 0 || !this.hasPermission('leads.read')) return;

    if (this.sourceHistoryContactId() === contact.id) {
      this.sourceHistoryContactId.set(null);
      this.sourceHistory.set([]);
      this.sourceHistoryLoading.set(false);
      return;
    }

    this.sourceHistoryContactId.set(contact.id);
    this.sourceHistory.set([]);
    this.sourceHistoryLoading.set(true);

    forkJoin(
      leads.map((lead) => this.leadApi.history(lead.id))
    ).subscribe({
      next: (histories) => {
        this.sourceHistory.set(
          leads.map((lead, index) => ({
            leadId: lead.id,
            leadName: lead.name,
            cycles: histories[index]
          }))
        );

        this.sourceHistoryLoading.set(false);
      },
      error: (failure: unknown) => {
        this.error.set(
          apiError(failure, 'The original Lead history could not be loaded.')
        );

        this.sourceHistoryLoading.set(false);
      }
    });
  }

  sourceOutcomeLabel(
    outcome: LeadWorkCycleHistoryRecord['outcome']
  ): string {
    if (!outcome) return 'In progress';

    return ({
      WON_DEAL: 'Won deal',
      LOST_DEAL: 'Lost deal',
      QUALIFIED: 'Qualified',
      NOT_INTERESTED: 'Not interested',
      DISQUALIFIED: 'Disqualified',
      NO_RESPONSE: 'No response'
    } as const)[outcome];
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');

    this.api.listCompanies().subscribe({
      next: (companies) => {
        this.companies.set(companies);

        this.api.listContacts().subscribe({
          next: (contacts) => {
            this.contacts.set(contacts);
            this.loading.set(false);
          },
          error: (failure: unknown) => {
            this.error.set(
              apiError(failure, 'Contacts could not be loaded.')
            );
            this.loading.set(false);
          }
        });
      },
      error: (failure: unknown) => {
        this.error.set(
          apiError(
            failure,
            'Companies needed for the contact form could not be loaded.'
          )
        );
        this.loading.set(false);
      }
    });
  }

  // Open the edit form for the selected contact.
  edit(contact: CrmContactRecord): void {
    this.editingId.set(contact.id);

    this.editForm = {
      firstName: contact.firstName,
      lastName: contact.lastName,
      jobTitle: contact.jobTitle ?? '',
      email: contact.email ?? '',
      phone: contact.phone ?? '',
      source: contact.source ?? '',
      companyId: contact.companyId
    };

    // Close other expanded sections for a cleaner layout.
    this.tasksContactId.set(null);
    this.sourceHistoryContactId.set(null);
    this.sourceHistory.set([]);

    this.error.set('');
    this.success.set('');
  }

  // Cancel inline editing without affecting the create form.
  cancelEdit(form?: NgForm): void {
    this.editingId.set(null);
    this.editForm = emptyContactForm();
    form?.resetForm(this.editForm);
  }

  // Create a new contact using the top form.
  submit(form: NgForm): void {
    this.error.set('');
    this.success.set('');

    if (form.invalid || this.saving()) {
      form.control.markAllAsTouched();
      return;
    }

    this.saving.set(true);

    const request = this.buildRequest(this.form);

    this.api.createContact(request).subscribe({
      next: (contact) => {
        this.contacts.update((items) =>
          [...items, contact].sort(byName)
        );

        this.success.set('Contact added to this workspace.');

        this.form = emptyContactForm();
        form.resetForm(this.form);

        this.saving.set(false);
      },
      error: (failure: unknown) => {
        this.error.set(
          apiError(failure, 'Contact could not be saved.')
        );
        this.saving.set(false);
      }
    });
  }

  // Save changes from the inline edit form.
  submitEdit(form: NgForm): void {
    this.error.set('');
    this.success.set('');

    const id = this.editingId();

    if (!id || form.invalid || this.saving()) {
      form.control.markAllAsTouched();
      return;
    }

    this.saving.set(true);

    const request = this.buildRequest(this.editForm);

    this.api.updateContact(id, request).subscribe({
      next: (contact) => {
        this.contacts.update((items) =>
          items
            .map((item) => item.id === id ? contact : item)
            .sort(byName)
        );

        this.success.set('Contact updated.');

        this.cancelEdit(form);
        this.saving.set(false);
      },
      error: (failure: unknown) => {
        this.error.set(
          apiError(failure, 'Contact could not be saved.')
        );
        this.saving.set(false);
      }
    });
  }

  private buildRequest(form: ContactForm): SaveCrmContactRequest {
    return {
      ...form,
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      jobTitle: optional(form.jobTitle),
      email: optional(form.email)?.toLowerCase() ?? null,
      phone: optional(form.phone),
      source: optional(form.source),
      companyId: form.companyId || null
    };
  }

  remove(contact: CrmContactRecord): void {
    if (!window.confirm(`Delete ${contact.firstName} ${contact.lastName}?`)) {
      return;
    }

    this.error.set('');
    this.success.set('');

    this.api.deleteContact(contact.id).subscribe({
      next: () => {
        this.contacts.update((items) =>
          items.filter((item) => item.id !== contact.id)
        );

        if (this.editingId() === contact.id) {
          this.cancelEdit();
        }

        this.success.set('Contact deleted.');
      },
      error: (failure: unknown) => {
        this.error.set(
          apiError(failure, 'Contact could not be deleted.')
        );
      }
    });
  }
}

function emptyContactForm(): ContactForm {
  return {
    firstName: '',
    lastName: '',
    jobTitle: '',
    email: '',
    phone: '',
    source: '',
    companyId: null
  };
}

function optional(value: string | null): string | null {
  return value?.trim() || null;
}

function byName(
  a: CrmContactRecord,
  b: CrmContactRecord
): number {
  return (
    a.lastName.localeCompare(b.lastName) ||
    a.firstName.localeCompare(b.firstName)
  );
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