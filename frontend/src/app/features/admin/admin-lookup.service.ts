import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../../core/api';
import { AdminLookupItem, LookupType } from '../../core/models/lookup.model';
import { Page } from '../../core/models/page.model';
import { LookupService } from '../../core/services/lookup.service';

export interface LookupQuery {
  search: string;
  page: number;
  size: number;
  sort: 'name' | 'id';
  dir: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class AdminLookupService {
  private readonly http = inject(HttpClient);
  private readonly lookups = inject(LookupService);

  list(type: LookupType, query: LookupQuery): Observable<Page<AdminLookupItem>> {
    return this.http.get<Page<AdminLookupItem>>(this.url(type), {
      params: new HttpParams({ fromObject: { ...query } }),
    });
  }

  create(type: LookupType, name: string): Observable<AdminLookupItem> {
    return this.http
      .post<AdminLookupItem>(this.url(type), { name })
      .pipe(tap(() => this.lookups.refresh()));
  }

  update(type: LookupType, id: number, name: string): Observable<AdminLookupItem> {
    return this.http
      .put<AdminLookupItem>(`${this.url(type)}/${id}`, { name })
      .pipe(tap(() => this.lookups.refresh()));
  }

  delete(type: LookupType, id: number): Observable<void> {
    return this.http
      .delete<void>(`${this.url(type)}/${id}`)
      .pipe(tap(() => this.lookups.refresh()));
  }

  private url(type: LookupType): string {
    return `${API_URL}/admin/lookups/${type}`;
  }
}
