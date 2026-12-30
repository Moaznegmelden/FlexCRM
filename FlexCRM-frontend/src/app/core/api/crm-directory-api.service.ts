import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export interface CrmCompanyRecord {
  id: string;
  name: string;
  industry: string | null;
  website: string | null;
  email: string | null;
  phone: string | null;
  city: string | null;
  country: string | null;
  createdAt: string;
}

export interface SaveCrmCompanyRequest {
  name: string;
  industry: string | null;
  website: string | null;
  email: string | null;
  phone: string | null;
  city: string | null;
  country: string | null;
}

export interface CrmContactRecord {
  id: string;
  sourceLeadId: string | null;
  sourceLeadIds: string[];
  sourceLeads: { id: string; name: string }[];
  firstName: string;
  lastName: string;
  jobTitle: string | null;
  email: string | null;
  phone: string | null;
  source: string | null;
  sourceCampaignId: string | null;
  sourceCampaignName: string | null;
  companyId: string | null;
  companyName: string | null;
  createdAt: string;
}

export interface SaveCrmContactRequest {
  firstName: string;
  lastName: string;
  jobTitle: string | null;
  email: string | null;
  phone: string | null;
  source: string | null;
  companyId: string | null;
}

export type DealStage = string;
export type DealStatus = 'OPEN' | 'WON' | 'LOST';
export type DealActivityType = 'CALL' | 'EMAIL' | 'MEETING' | 'NOTE' | 'TASK';

export interface DealPipelineStageRecord {
  id: string;
  key: string;
  label: string;
  probability: number;
  sortOrder: number;
  active: boolean;
}

export interface CrmDealRecord {
  id: string;
  contactId: string;
  contactName: string;
  contactEmail: string | null;
  companyName: string | null;
  sourceLeadId: string | null;
  campaignId: string | null;
  campaignName: string | null;
  title: string;
  amount: number | null;
  currency: string;
    expectedCloseDate: string | null;
  stage: DealStage;
  stageKey: string;
  stageName: string;
  stageProbability: number;
  status: DealStatus;
  closeReason: string | null;
  returnedToLeads: boolean;
  createdAt: string;
  updatedAt: string;
  closedAt: string | null;
}

export interface CrmDealActivityRecord {
  id: string;
  activityType: DealActivityType;
  result: string | null;
  feedback: string;
  createdAt: string;
  createdBy: string;
}

@Injectable({ providedIn: 'root' })
export class CrmDirectoryApiService {
  private readonly http = inject(HttpClient);

  listCompanies(): Observable<CrmCompanyRecord[]> {
    return this.http.get<CrmCompanyRecord[]>('/api/crm/companies');
  }

  createCompany(request: SaveCrmCompanyRequest): Observable<CrmCompanyRecord> {
    return this.withCsrf(() => this.http.post<CrmCompanyRecord>('/api/crm/companies', request));
  }

  updateCompany(id: string, request: SaveCrmCompanyRequest): Observable<CrmCompanyRecord> {
    return this.withCsrf(() => this.http.put<CrmCompanyRecord>(`/api/crm/companies/${encodeURIComponent(id)}`, request));
  }

  deleteCompany(id: string): Observable<void> {
    return this.withCsrf(() => this.http.delete<void>(`/api/crm/companies/${encodeURIComponent(id)}`));
  }

  listContacts(): Observable<CrmContactRecord[]> {
    return this.http.get<CrmContactRecord[]>('/api/crm/contacts');
  }

  createContact(request: SaveCrmContactRequest): Observable<CrmContactRecord> {
    return this.withCsrf(() => this.http.post<CrmContactRecord>('/api/crm/contacts', request));
  }

  updateContact(id: string, request: SaveCrmContactRequest): Observable<CrmContactRecord> {
    return this.withCsrf(() => this.http.put<CrmContactRecord>(`/api/crm/contacts/${encodeURIComponent(id)}`, request));
  }

  deleteContact(id: string): Observable<void> {
    return this.withCsrf(() => this.http.delete<void>(`/api/crm/contacts/${encodeURIComponent(id)}`));
  }

  listDeals(): Observable<CrmDealRecord[]> { return this.http.get<CrmDealRecord[]>('/api/crm/deals'); }

  listDealStages(): Observable<DealPipelineStageRecord[]> {
    return this.http.get<DealPipelineStageRecord[]>('/api/crm/deal-stages');
  }

  createDealStage(request: { label: string; probability: number }): Observable<DealPipelineStageRecord> {
    return this.withCsrf(() => this.http.post<DealPipelineStageRecord>('/api/crm/deal-stages', request));
  }

  updateDealPipelineStage(id: string, request: { label: string; probability: number }): Observable<DealPipelineStageRecord> {
    return this.withCsrf(() => this.http.put<DealPipelineStageRecord>(`/api/crm/deal-stages/${encodeURIComponent(id)}`, request));
  }

  reorderDealStages(stageIds: string[]): Observable<DealPipelineStageRecord[]> {
    return this.withCsrf(() => this.http.put<DealPipelineStageRecord[]>('/api/crm/deal-stages/order', { stageIds }));
  }

  setDealStageActive(id: string, active: boolean): Observable<DealPipelineStageRecord> {
    return this.withCsrf(() => this.http.put<DealPipelineStageRecord>(`/api/crm/deal-stages/${encodeURIComponent(id)}/active`, { active }));
  }

  createDeal(request: { contactId: string; title: string; amount: number | null; currency: string; stage: DealStage; expectedCloseDate: string; sourceLeadId: string | null }): Observable<CrmDealRecord> {
    return this.withCsrf(() => this.http.post<CrmDealRecord>('/api/crm/deals', request));
  }

  updateDealExpectedCloseDate(id: string, expectedCloseDate: string): Observable<CrmDealRecord> {
    return this.withCsrf(() => this.http.put<CrmDealRecord>(
      `/api/crm/deals/${encodeURIComponent(id)}/expected-close-date`, { expectedCloseDate }
    ));
  }

  updateDealStage(id: string, stage: DealStage): Observable<CrmDealRecord> {
    return this.withCsrf(() => this.http.put<CrmDealRecord>(`/api/crm/deals/${encodeURIComponent(id)}/stage`, { stage }));
  }

  closeDeal(id: string, status: 'WON' | 'LOST', returnToLeads: boolean, reason: string): Observable<CrmDealRecord> {
    return this.withCsrf(() => this.http.post<CrmDealRecord>(`/api/crm/deals/${encodeURIComponent(id)}/close`, { status, returnToLeads, reason }));
  }

  dealActivities(id: string): Observable<CrmDealActivityRecord[]> {
    return this.http.get<CrmDealActivityRecord[]>(`/api/crm/deals/${encodeURIComponent(id)}/activities`);
  }

  logDealActivity(id: string, request: { activityType: DealActivityType; result: string | null; feedback: string }): Observable<CrmDealActivityRecord> {
    return this.withCsrf(() => this.http.post<CrmDealActivityRecord>(`/api/crm/deals/${encodeURIComponent(id)}/activities`, request));
  }

  private withCsrf<T>(request: () => Observable<T>): Observable<T> {
    return this.http.get('/api/auth/csrf').pipe(map(() => undefined), switchMap(request));
  }
}
