import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { RecipeService } from '../../core/services/recipe.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { ToastContainerComponent } from '../../shared/components/toast-container/toast-container.component';
import { RecipeDetails } from '../../core/models/recipe.model';
import { apiErrorMessage, fileUrl } from '../../core/api';

@Component({
  selector: 'app-recipe-details-page',
  imports: [RouterLink, ToastContainerComponent],
  template: `
    <main class="mx-auto w-full max-w-4xl px-4 py-10">
      @if (loading()) { <p>Loading recipe…</p> }
      @else if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
      @else if (recipe(); as r) {
        <a routerLink="/recipes/mine" class="link">← My recipes</a>
        <h1 class="mt-4 text-4xl font-bold text-[#562C15]">{{ r.title }}</h1>
        @if (r.mainPhotoUrl) { <img [src]="fileUrl(r.mainPhotoUrl)" [alt]="r.title" class="mt-6 max-h-120 w-full rounded-xl object-cover" /> }
        <div class="mt-4 flex flex-wrap gap-3 text-sm"><span>{{ r.totalTime }} min</span><span>{{ r.servings }} servings</span>@if (r.calories !== null) { <span>{{ r.calories }} kcal</span> }</div>
        @if (r.story) { <p class="mt-5 whitespace-pre-line">{{ r.story }}</p> }
        @if (r.allergens.length) { <section class="mt-6"><h2 class="mb-2 text-xl font-bold">Allergens</h2><div class="flex flex-wrap gap-2">@for (a of r.allergens; track a) { <span class="badge badge-warning">{{ a }}</span> }</div></section> }
        <section class="mt-8"><h2 class="text-2xl font-bold">Ingredients</h2><ul class="mt-3 list-disc pl-6">@for (i of r.ingredients; track i.ingredientId) { <li>{{ i.name }} — {{ i.quantity ?? 'to taste' }} {{ i.unit }}</li> }</ul></section>
        <section class="mt-8"><h2 class="text-2xl font-bold">Preparation</h2><ol class="mt-3 list-decimal space-y-4 pl-6">@for (s of r.steps; track s.stepNumber) { <li><strong>{{ s.title }}</strong>@if (s.duration) { <span> ({{ s.duration }} min)</span> }@if (s.description) { <p>{{ s.description }}</p> }</li> }</ol></section>
        @if (isAuthor(r)) {
          <div class="mt-10 flex gap-3 border-t border-base-300 pt-6">
            <a [routerLink]="['/recipes', r.id, 'edit']" class="btn btn-primary">Edit</a>
            <button class="btn btn-error" [disabled]="deleting()" (click)="remove(r)">Delete</button>
          </div>
        }
      }
    </main>
    <app-toast-container />
  `,
})
export class RecipeDetailsPageComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(RecipeService);
  private readonly auth = inject(AuthService);
  private readonly toasts = inject(ToastService);
  protected readonly recipe = signal<RecipeDetails | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly deleting = signal(false);
  protected readonly fileUrl = fileUrl;
  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.service.getById(id).subscribe({
      next: (r) => { this.recipe.set(r); this.loading.set(false); },
      error: (e) => { this.error.set(apiErrorMessage(e, 'Could not load the recipe.')); this.loading.set(false); },
    });
  }
  protected isAuthor(r: RecipeDetails): boolean { return !!r.author && r.author.username === this.auth.getUsername(); }
  protected remove(r: RecipeDetails): void {
    if (!confirm(`Delete "${r.title}"? This action cannot be undone.`)) return;
    this.deleting.set(true);
    this.service.delete(r.id).subscribe({
      next: () => { this.toasts.success('Recipe deleted successfully.'); this.router.navigate(['/recipes/mine']); },
      error: (e) => { this.deleting.set(false); this.toasts.error(apiErrorMessage(e, 'Could not delete recipe.')); },
    });
  }
}
