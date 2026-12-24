import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../api';
import { Complaint, CreateComplaintRequest } from '../models/complaint.model';
import { Page } from '../models/page.model';

// Own reports of inappropriate content.
@Injectable({ providedIn: 'root' })
export class ComplaintService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/users/me/complaints`;

  submit(request: CreateComplaintRequest): Observable<Complaint> {
    return this.http.post<Complaint>(this.url, request);
  }

  listMine(page: number, size: number): Observable<Page<Complaint>> {
    return this.http.get<Page<Complaint>>(this.url, {
      params: new HttpParams({ fromObject: { page, size } }),
    });
  }

  // only while the status is NEW
  withdraw(id: number): Observable<Complaint> {
    return this.http.post<Complaint>(`${this.url}/${id}/withdraw`, null);
  }
}
