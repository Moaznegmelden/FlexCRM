import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface DashboardOverview {
  leadsTotal: number | null;
  newLeadsLast30Days: number | null;
  newLeadsPrevious30Days: number | null;
  leadsByMonth: { month: string; total: number }[];
  leadsBySource: { source: string; total: number }[];
  contactsTotal: number | null;
  companiesTotal: number | null;
  openDealsTotal: number | null;
  pipeline: {
    stageId: string;
    stageName: string;
    probability: number;
    openDealCount: number;
    amounts: { currency: string; openAmount: number; weightedForecast: number }[];
  }[];
  forecastByCloseMonth: {
    period: string;
    openDealCount: number;
    amounts: { currency: string; openAmount: number; weightedForecast: number }[];
  }[];
  overdueDeals: {
    period: string;
    openDealCount: number;
    amounts: { currency: string; openAmount: number; weightedForecast: number }[];
  } | null;
  openDealsWithoutExpectedCloseDate: number | null;
}

@Injectable({ providedIn: 'root' })
export class DashboardApiService {
  private readonly http = inject(HttpClient);

  getOverview(): Observable<DashboardOverview> {
    return this.http.get<DashboardOverview>('/api/dashboard/overview');
  }
}
