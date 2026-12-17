import { HttpClient, HttpEvent, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';
import { API_URL } from '../api';
import {
  CreateRecipeRequest,
  GeocodingResult,
  IngredientDetails,
  RecipeDetails,
  RecipeFiles,
} from '../models/recipe.model';

@Injectable({ providedIn: 'root' })
export class RecipeService {
  private readonly http = inject(HttpClient);
  // absolute URL (API_URL), otherwise authInterceptor does not add the token
  private readonly url = `${API_URL}/recipes`;

  getNewest(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(`${this.url}/newest`);
  }

  getPopular(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(`${this.url}/popular`);
  }

  getById(id: number): Observable<RecipeDetails> {
    return this.http.get<RecipeDetails>(`${this.url}/${id}`);
  }

  getMine(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(`${this.url}/mine`);
  }

  update(id: number, request: CreateRecipeRequest): Observable<RecipeDetails> {
    return this.http.put<RecipeDetails>(`${this.url}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  // multipart/form-data: JSON part "recipe" + files. Emits upload progress events,
  // the last event is the HttpResponse with the saved recipe.
  create(request: CreateRecipeRequest, files: RecipeFiles): Observable<HttpEvent<RecipeDetails>> {
    const body = new FormData();
    // the JSON part needs its own content type, so Spring can read it as @RequestPart
    body.append('recipe', new Blob([JSON.stringify(request)], { type: 'application/json' }));
    body.append('mainPhoto', files.mainPhoto);
    for (const photo of files.photos) body.append('photos', photo);
    if (files.video) body.append('video', files.video);
    // no Content-Type header: the browser adds multipart/form-data with the boundary
    return this.http.post<RecipeDetails>(this.url, body, { reportProgress: true, observe: 'events' });
  }

  // ingredients with their default unit and allergens (for the recipe form)
  getIngredientOptions(): Observable<IngredientDetails[]> {
    return this.http.get<IngredientDetails[]>(`${API_URL}/ingredients/details`);
  }

  geocode(place: { country: string; region: string; city: string }): Observable<GeocodingResult[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(place)) {
      if (value.trim()) params = params.set(key, value.trim());
    }
    return this.http.get<GeocodingResult[]>(`${API_URL}/geocoding/search`, { params });
  }
}
