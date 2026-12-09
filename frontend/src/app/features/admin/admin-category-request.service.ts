import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../../core/api';
import { CategoryRequest, CategoryRequestStatus } from '../../core/models/category-request.model';
import { Page } from '../../core/models/page.model';
import { LookupService } from '../../core/services/lookup.service';

// '' = all statuses
export type CategoryRequestFilter = CategoryRequestStatus | '';

@Injectable({ providedIn: 'root' })
export class AdminCategoryRequestService {
  private readonly http = inject(HttpClient);
  private readonly lookups = inject(LookupService);
  private readonly url = `${API_URL}/admin/category-requests`;

  list(query: { status: CategoryRequestFilter; page: number; size: number }): Observable<Page<CategoryRequest>> {
    return this.http.get<Page<CategoryRequest>>(this.url, { params: new HttpParams({ fromObject: query }) });
  }

  // accepting can create a new category, so cached lookup lists are refreshed
  accept(id: number): Observable<CategoryRequest> {
    return this.http
      .post<CategoryRequest>(`${this.url}/${id}/accept`, null)
      .pipe(tap(() => this.lookups.refresh()));
  }

  reject(id: number, alternativeCategoryId: number | null): Observable<CategoryRequest> {
    return this.http.post<CategoryRequest>(`${this.url}/${id}/reject`, { alternativeCategoryId });
  }
}
