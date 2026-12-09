import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api';
import { AppNotification } from '../models/notification.model';
import { Page } from '../models/page.model';

// Own notifications. unreadCount is shown as a badge in the navbar.
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/users/me/notifications`;

  private readonly unread = signal(0);
  readonly unreadCount = this.unread.asReadonly();

  list(page: number, size: number): Observable<Page<AppNotification>> {
    return this.http.get<Page<AppNotification>>(this.url, {
      params: new HttpParams({ fromObject: { page, size } }),
    });
  }

  refreshUnread(): void {
    this.http.get<{ count: number }>(`${this.url}/unread-count`).subscribe({
      next: (r) => this.unread.set(r.count),
      error: () => {}, // the badge is not important enough to show an error
    });
  }

  setRead(id: number, read: boolean): Observable<AppNotification> {
    return this.http
      .patch<AppNotification>(`${this.url}/${id}`, { read })
      .pipe(tap(() => this.refreshUnread()));
  }

  markAllRead(): Observable<void> {
    return this.http.post<void>(`${this.url}/read-all`, null).pipe(tap(() => this.unread.set(0)));
  }

  // after sign-out
  clear(): void {
    this.unread.set(0);
  }
}
