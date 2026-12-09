import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../../../core/api';
import {
  CategoryRequest,
  CreateCategoryRequest,
  IngredientOption,
} from '../../../core/models/category-request.model';

@Injectable({ providedIn: 'root' })
export class CategoryRequestService {
  private readonly http = inject(HttpClient);

  getIngredients(): Observable<IngredientOption[]> {
    return this.http.get<IngredientOption[]>(`${API_URL}/ingredients`);
  }

  submit(request: CreateCategoryRequest): Observable<CategoryRequest> {
    return this.http.post<CategoryRequest>(`${API_URL}/users/me/category-requests`, request);
  }
}
