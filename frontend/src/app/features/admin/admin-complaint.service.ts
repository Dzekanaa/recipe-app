import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../../core/api';
import { Complaint } from '../../core/models/complaint.model';
import { Page } from '../../core/models/page.model';

export type ComplaintView = 'ACTIVE' | 'PROCESSED';

export type ComplaintSort = 'date' | 'recipe' | 'reporter' | 'reason' | 'status';

export interface ComplaintQuery {
  view: ComplaintView;
  search: string;
  sort: ComplaintSort;
  direction: 'asc' | 'desc';
  page: number;
  size: number;
}

// Reports of all users (admins only).
@Injectable({ providedIn: 'root' })
export class AdminComplaintService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/complaints`;

  list(query: ComplaintQuery): Observable<Page<Complaint>> {
    return this.http.get<Page<Complaint>>(this.url, {
      params: new HttpParams({ fromObject: { ...query } }),
    });
  }

  get(id: number): Observable<Complaint> {
    return this.http.get<Complaint>(`${this.url}/${id}`);
  }

  accept(id: number, removeContent: boolean): Observable<Complaint> {
    return this.http.post<Complaint>(`${this.url}/${id}/accept`, { removeContent });
  }

  reject(id: number, reason: string): Observable<Complaint> {
    return this.http.post<Complaint>(`${this.url}/${id}/reject`, { reason });
  }
}
