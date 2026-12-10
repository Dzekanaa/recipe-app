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
}
