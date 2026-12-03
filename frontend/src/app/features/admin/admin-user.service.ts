import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../../core/api';
import { Page } from '../../core/models/page.model';
import { AdminUser } from '../../core/models/user.model';

@Injectable({ providedIn: 'root' })
export class AdminUserService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/users`;

  list(query: { search: string; page: number; size: number }): Observable<Page<AdminUser>> {
    return this.http.get<Page<AdminUser>>(this.url, { params: new HttpParams({ fromObject: query }) });
  }

  assignAdminRole(id: number): Observable<AdminUser> {
    return this.http.post<AdminUser>(`${this.url}/${id}/admin-role`, null);
  }
}
