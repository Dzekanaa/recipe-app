import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';

@Injectable({ providedIn: 'root' })
export class RecipeService {
  private readonly http = inject(HttpClient);
  private readonly API = '/api/recipes';

  getNewest(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(`${this.API}/newest`);
  }

  getPopular(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(`${this.API}/popular`);
  }
}
