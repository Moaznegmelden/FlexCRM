import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, switchMap } from 'rxjs';

export type CrmTaskStatus = 'OPEN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type CrmTaskPriority = 'LOW' | 'NORMAL' | 'HIGH';
export type CrmTaskTargetType = 'LEAD' | 'CONTACT' | 'DEAL';

export interface CrmTaskRecord {
  id: string;
  title: string;
  description: string | null;
  dueDate: string;
  status: CrmTaskStatus;
  priority: CrmTaskPriority;
  assignedToUserId: string;
  assignedToName: string;
  createdByUserId: string;
  createdByName: string;
  targetType: CrmTaskTargetType | null;
  targetId: string | null;
  targetName: string | null;
  createdAt: string;
  updatedAt: string;
  completedAt: string | null;
}

export interface SaveCrmTaskRequest {
  title: string;
  description: string | null;
  dueDate: string;
  priority: CrmTaskPriority;
  assignedToUserId: string;
  targetType: CrmTaskTargetType | null;
  targetId: string | null;
}

export interface CrmTaskAssignee {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
}

@Injectable({ providedIn: 'root' })
export class CrmTaskApiService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = '/api/crm/tasks';

  list(): Observable<CrmTaskRecord[]> {
    return this.http.get<CrmTaskRecord[]>(this.endpoint);
  }

  myUpcoming(): Observable<CrmTaskRecord[]> {
    return this.http.get<CrmTaskRecord[]>(this.endpoint + '/my-upcoming');
  }

  related(targetType: CrmTaskTargetType, targetId: string): Observable<CrmTaskRecord[]> {
    return this.http.get<CrmTaskRecord[]>(
      this.endpoint + '/related/' + encodeURIComponent(targetType) + '/' + encodeURIComponent(targetId)
    );
  }

  assignees(): Observable<CrmTaskAssignee[]> {
    return this.http.get<CrmTaskAssignee[]>(this.endpoint + '/assignees');
  }

  create(request: SaveCrmTaskRequest): Observable<CrmTaskRecord> {
    return this.withCsrf(() => this.http.post<CrmTaskRecord>(this.endpoint, request));
  }

  update(id: string, request: SaveCrmTaskRequest): Observable<CrmTaskRecord> {
    return this.withCsrf(() => this.http.put<CrmTaskRecord>(this.endpoint + '/' + encodeURIComponent(id), request));
  }

  updateStatus(id: string, status: CrmTaskStatus): Observable<CrmTaskRecord> {
    return this.withCsrf(() => this.http.put<CrmTaskRecord>(
      this.endpoint + '/' + encodeURIComponent(id) + '/status', { status }
    ));
  }

  delete(id: string): Observable<void> {
    return this.withCsrf(() => this.http.delete<void>(this.endpoint + '/' + encodeURIComponent(id)));
  }

  private withCsrf<T>(action: () => Observable<T>): Observable<T> {
    return this.http.get('/api/auth/csrf').pipe(map(() => undefined), switchMap(action));
  }
}
