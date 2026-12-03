import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { API_URL } from '../../core/api';
import { Profile, Region, UpdateProfileRequest } from '../../core/models/profile.model';

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/users`;

  // regions never change while the app runs, so load them once
  private readonly regions$ = this.http.get<Region[]>(`${API_URL}/regions`).pipe(shareReplay(1));

  getMe(): Observable<Profile> {
    return this.http.get<Profile>(`${this.url}/me`);
  }

  getByUsername(username: string): Observable<Profile> {
    return this.http.get<Profile>(`${this.url}/${encodeURIComponent(username)}`);
  }

  update(request: UpdateProfileRequest): Observable<Profile> {
    return this.http.put<Profile>(`${this.url}/me`, request);
  }

  uploadPicture(file: File): Observable<Profile> {
    const body = new FormData();
    body.append('file', file);
    // no Content-Type header: the browser adds multipart/form-data with the boundary
    return this.http.post<Profile>(`${this.url}/me/picture`, body);
  }

  deletePicture(): Observable<Profile> {
    return this.http.delete<Profile>(`${this.url}/me/picture`);
  }

  getRegions(): Observable<Region[]> {
    return this.regions$;
  }
}
