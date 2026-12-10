import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api';
import { LoginRequest, LoginResponse } from '../models/auth.model';
import { Role } from '../models/user.model';

interface JwtPayload {
  sub?: string;
  role?: Role;
  exp?: number; // seconds since 1970
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly TOKEN_KEY = 'token';

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, request).pipe(
      // the session is the JWT in localStorage; the interceptor and guards read it from there
      tap((response) => localStorage.setItem(this.TOKEN_KEY, response.token)),
    );
  }

  getToken(): string | null {
    return localStorage.getItem(this.TOKEN_KEY);
  }

  // a token exists and has not expired
  isLoggedIn(): boolean {
    const payload = this.payload();
    return !!payload && (!payload.exp || payload.exp * 1000 > Date.now());
  }

  // stores the JWT, i.e. signs the user in (used after the account is activated)
  saveToken(token: string): void {
    localStorage.setItem(this.TOKEN_KEY, token);
  }

  logout(): void {
    localStorage.removeItem(this.TOKEN_KEY);
  }

  getUsername(): string | null {
    return this.isLoggedIn() ? (this.payload()?.sub ?? null) : null;
  }

  // "role" claim from the JWT (set by the backend: ADMIN | USER)
  getRole(): Role | null {
    return this.isLoggedIn() ? (this.payload()?.role ?? null) : null;
  }

  isAdmin(): boolean {
    return this.getRole() === 'ADMIN';
  }

  private payload(): JwtPayload | null {
    const token = this.getToken();
    if (!token) return null;
    try {
      // JWT uses base64url ("-" and "_", no padding); atob only understands plain base64
      const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      return JSON.parse(atob(padded)) as JwtPayload;
    } catch {
      return null;
    }
  }
}
