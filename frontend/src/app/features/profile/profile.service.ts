import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, shareReplay, tap } from 'rxjs';
import { API_URL } from '../../core/api';
import {
  ChangePasswordRequest,
  Profile,
  Region,
  UpdateProfileRequest,
} from '../../core/models/profile.model';

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/users`;

  // regions never change while the app runs, so load them once
  private readonly regions$ = this.http.get<Region[]>(`${API_URL}/regions`).pipe(shareReplay(1));

  // profile of the signed-in user (navbar avatar); updated after every change below
  private readonly me = signal<Profile | null>(null);
  readonly currentProfile = this.me.asReadonly();

  loadCurrent(): void {
    this.getMe().subscribe({ error: () => this.me.set(null) });
  }

  clearCurrent(): void {
    this.me.set(null);
  }

  getMe(): Observable<Profile> {
    return this.http.get<Profile>(`${this.url}/me`).pipe(tap((p) => this.me.set(p)));
  }

  getByUsername(username: string): Observable<Profile> {
    return this.http.get<Profile>(`${this.url}/${encodeURIComponent(username)}`);
  }

  update(request: UpdateProfileRequest): Observable<Profile> {
    return this.http.put<Profile>(`${this.url}/me`, request).pipe(tap((p) => this.me.set(p)));
  }

  // 204 No Content on success; 400 with { message } if the current password is wrong
  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.put<void>(`${this.url}/me/password`, request);
  }

  uploadPicture(file: File): Observable<Profile> {
    const body = new FormData();
    body.append('file', file);
    // no Content-Type header: the browser adds multipart/form-data with the boundary
    return this.http.post<Profile>(`${this.url}/me/picture`, body).pipe(tap((p) => this.me.set(p)));
  }

  deletePicture(): Observable<Profile> {
    return this.http.delete<Profile>(`${this.url}/me/picture`).pipe(tap((p) => this.me.set(p)));
  }

  getRegions(): Observable<Region[]> {
    return this.regions$;
  }
}
