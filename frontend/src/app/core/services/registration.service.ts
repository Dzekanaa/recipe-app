import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API_URL } from '../api';
import {
  ActivationResponse,
  AvailabilityResponse,
  RegisterRequest,
  RegisterResponse,
} from '../models/register.model';

// Registration endpoints under /api/auth (no token needed).
@Injectable({ providedIn: 'root' })
export class RegistrationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/auth`;

  register(request: RegisterRequest): Observable<RegisterResponse> {
    return this.http.post<RegisterResponse>(`${this.url}/register`, request);
  }

  // confirms the token from the activation e-mail
  activate(token: string): Observable<ActivationResponse> {
    return this.http.post<ActivationResponse>(`${this.url}/activate`, { token });
  }

  // true when no account uses this username (case-insensitive)
  isUsernameAvailable(username: string): Observable<boolean> {
    return this.http
      .get<AvailabilityResponse>(`${this.url}/username-available`, {
        params: new HttpParams().set('username', username),
      })
      .pipe(map((r) => r.available));
  }

  // true when no account uses this e-mail address
  isEmailAvailable(email: string): Observable<boolean> {
    return this.http
      .get<AvailabilityResponse>(`${this.url}/email-available`, {
        params: new HttpParams().set('email', email),
      })
      .pipe(map((r) => r.available));
  }
}
