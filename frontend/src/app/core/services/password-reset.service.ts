import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../api';

// "Forgot password" endpoints under /api/auth (no token needed).
// Changing the password of a signed in user is ProfileService.changePassword().
@Injectable({ providedIn: 'root' })
export class PasswordResetService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/auth`;

  // POST /auth/forgot-password { email } -> 204
  // The backend answers the same way whether or not the e-mail is registered.
  requestReset(email: string): Observable<void> {
    return this.http.post<void>(`${this.url}/forgot-password`, { email });
  }

  // POST /auth/reset-password { token, newPassword } -> 204
  // 400 with { message } when the link is invalid, expired or already used
  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>(`${this.url}/reset-password`, { token, newPassword });
  }
}
