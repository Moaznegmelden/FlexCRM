import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export type CampaignStatus = 'DRAFT' | 'ACTIVE' | 'COMPLETED' | 'ARCHIVED';

export interface CampaignRecord {
  id: string;
  name: string;
  channel: string | null;
  objective: string | null;
  status: CampaignStatus;
  startDate: string | null;
  endDate: string | null;
  budget: number | null;
  leadCount: number;
  createdAt: string;
}

export interface SaveCampaignRequest {
  name: string;
  channel: string;
  objective: string;
  status: CampaignStatus;
  startDate: string | null;
  endDate: string | null;
  budget: number | null;
}

@Injectable({ providedIn: 'root' })
export class CampaignApiService {
  private readonly http = inject(HttpClient);

  list(): Observable<CampaignRecord[]> {
    return this.http.get<CampaignRecord[]>('/api/campaigns');
  }

  create(request: SaveCampaignRequest): Observable<CampaignRecord> {
    return this.withCsrf(() => this.http.post<CampaignRecord>('/api/campaigns', request));
  }

  update(id: string, request: SaveCampaignRequest): Observable<CampaignRecord> {
    return this.withCsrf(() => this.http.put<CampaignRecord>(`/api/campaigns/${id}`, request));
  }

  private withCsrf<T>(action: () => Observable<T>): Observable<T> {
    return this.http.get('/api/auth/csrf').pipe(map(() => undefined), switchMap(action));
  }
}
