import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { API_URL } from '../api';
import { Lookups } from '../models/lookup.model';

// Shared, cached lookup values for recipe forms and filters.
//
// Usage in a component:
//   private readonly lookups = inject(LookupService);
//   constructor() { this.lookups.load(); }
//   @for (c of lookups.courseTypes(); track c.id) { <option [value]="c.id">{{ c.name }}</option> }
//
// When the admin changes something, AdminLookupService calls refresh(),
// so every open form/filter gets the new values without reloading the page.
@Injectable({ providedIn: 'root' })
export class LookupService {
  private readonly http = inject(HttpClient);
  private readonly state = signal<Lookups | null>(null);
  private loading = false;

  readonly lookups = this.state.asReadonly();
  readonly courseTypes = computed(() => this.state()?.courseTypes ?? []);
  readonly mealTypes = computed(() => this.state()?.mealTypes ?? []);
  readonly dietTypes = computed(() => this.state()?.dietTypes ?? []);
  readonly ingredientCategories = computed(() => this.state()?.ingredientCategories ?? []);
  readonly allergens = computed(() => this.state()?.allergens ?? []);

  // loads once; later calls reuse the cached values
  load(): void {
    if (this.state() || this.loading) return;
    this.fetch();
  }

  // reloads only if someone already uses the values; otherwise the next load() gets fresh data
  refresh(): void {
    if (this.state()) this.fetch();
  }

  private fetch(): void {
    this.loading = true;
    this.http.get<Lookups>(`${API_URL}/lookups`).subscribe({
      next: (lookups) => this.state.set(lookups),
      error: () => (this.loading = false),
      complete: () => (this.loading = false),
    });
  }
}
