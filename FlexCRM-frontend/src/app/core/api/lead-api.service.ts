import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export interface LeadRecord {
  id: string;
  firstName: string;
  lastName: string;
  email: string | null;
  companyName: string | null;
  phone: string | null;
  source: string | null;
  createdAt: string;
}

export interface CreateLeadRequest {
  firstName: string;
  lastName: string;
  email: string | null;
  companyName: string;
  phone: string;
  source: string;
  leadType: LeadType;
  campaignId: string | null;
  campaignName?: string | null;
}

export type LeadType = 'FRESH' | 'COLD_CALL';
export type LeadQueueBucket = 'FRESH_LEADS' | 'COLD_CALLS' | 'PREVIOUS_CAMPAIGNS' | 'DISQUALIFIED';
export type LeadCycleOutcome = 'QUALIFIED' | 'WON_DEAL' | 'LOST_DEAL' | 'NOT_INTERESTED' | 'DISQUALIFIED' | 'NO_RESPONSE';
export type LeadActivityType = 'CALL' | 'NOTE' | 'FOLLOW_UP';

export interface LeadWorkCycleRecord extends Omit<LeadRecord, 'createdAt'> {
  leadId: string;
  leadType: LeadType;
  queueBucket: LeadQueueBucket;
  convertedContactId: string | null;
  status: 'ACTIVE' | 'COMPLETED';
  outcome: LeadCycleOutcome | null;
  campaignId: string | null;
  campaignName: string | null;
  startedAt: string;
  completedAt: string | null;
  completedBy: string | null;
  latestActionType: LeadActivityType | 'OUTCOME' | null;
  latestActionResult: string | null;
  latestFeedback: string | null;
  latestActionAt: string | null;
  latestActionBy: string | null;
  activityCount: number;
}

export interface LeadWorkCycleHistoryRecord {
  id: string;
  leadType: LeadType;
  status: 'ACTIVE' | 'COMPLETED';
  outcome: LeadCycleOutcome | null;
  campaignId: string | null;
  campaignName: string | null;
  startedAt: string;
  completedAt: string | null;
  completedBy: string | null;
  activities: LeadActivityRecord[];
}

export interface LeadActivityRecord {
  id: string;
  activityType: LeadActivityType | 'OUTCOME';
  result: string | null;
  feedback: string;
  createdAt: string;
  createdBy: string;
}

export interface LeadConversionContactMatch {
  id: string;
  name: string;
  email: string | null;
  phone: string | null;
  companyId: string | null;
  companyName: string | null;
}

export interface LeadConversionCompanyMatch {
  id: string;
  name: string;
}

export interface LeadConversionOptions {
  contactMatches: LeadConversionContactMatch[];
  companyMatches: LeadConversionCompanyMatch[];
}

export interface ConvertLeadToContactRequest {
  existingContactId: string | null;
  createNewContact: boolean;
  existingCompanyId: string | null;
  createNewCompany: boolean;
  skipCompany: boolean;
}

@Injectable({ providedIn: 'root' })
export class LeadApiService {
  private readonly http = inject(HttpClient);

  list(): Observable<LeadRecord[]> {
    return this.http.get<LeadRecord[]>('/api/leads');
  }

  workCycles(bucket: LeadQueueBucket): Observable<LeadWorkCycleRecord[]> {
    return this.http.get<LeadWorkCycleRecord[]>('/api/leads/work-cycles', { params: { bucket } });
  }

  create(request: CreateLeadRequest): Observable<LeadRecord> {
    return this.http.get('/api/auth/csrf').pipe(
      map(() => undefined),
      switchMap(() => this.http.post<LeadRecord>('/api/leads', request))
    );
  }

  import(requests: CreateLeadRequest[]): Observable<LeadRecord[]> {
    return this.http.get('/api/auth/csrf').pipe(
      map(() => undefined),
      switchMap(() => this.http.post<LeadRecord[]>('/api/leads/import', requests))
    );
  }

  activities(cycleId: string): Observable<LeadActivityRecord[]> {
    return this.http.get<LeadActivityRecord[]>(`/api/leads/work-cycles/${cycleId}/activities`);
  }

  history(leadId: string): Observable<LeadWorkCycleHistoryRecord[]> {
    return this.http.get<LeadWorkCycleHistoryRecord[]>(`/api/leads/${encodeURIComponent(leadId)}/history`);
  }

  logActivity(cycleId: string, request: { activityType: LeadActivityType; result: string; feedback: string }): Observable<LeadActivityRecord> {
    return this.withCsrf(() => this.http.post<LeadActivityRecord>(`/api/leads/work-cycles/${cycleId}/activities`, request));
  }

  conversionOptions(leadId: string): Observable<LeadConversionOptions> {
    return this.http.get<LeadConversionOptions>(`/api/leads/${encodeURIComponent(leadId)}/conversion-options`);
  }

  convertToContact(leadId: string, request: ConvertLeadToContactRequest): Observable<unknown> {
    return this.withCsrf(() => this.http.post<unknown>(`/api/leads/${encodeURIComponent(leadId)}/convert-to-contact`, request));
  }

  disqualify(cycleId: string, reason: string): Observable<void> {
    return this.withCsrf(() => this.http.post<void>(`/api/leads/work-cycles/${encodeURIComponent(cycleId)}/disqualify`, { reason }));
  }

  private withCsrf<T>(action: () => Observable<T>): Observable<T> {
    return this.http.get('/api/auth/csrf').pipe(map(() => undefined), switchMap(action));
  }
}
