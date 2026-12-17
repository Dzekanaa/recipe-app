import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RecipeService } from '../../core/services/recipe.service';
import { apiErrorMessage, fileUrl } from '../../core/api';
import { RecipeCardComponent } from '../../shared/components/recipe-card/recipe-card.component';
import { ToastContainerComponent } from '../../shared/components/toast-container/toast-container.component';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';
import { DurationPipe } from '../../shared/pipes/duration.pipe';

@Component({
  selector: 'app-my-recipes-page',
  imports: [RouterLink, RecipeCardComponent, DurationPipe, ToastContainerComponent],
  template: `
    <main class="mx-auto w-full max-w-180 px-4 pt-12 pb-16">
      <div class="mb-6 flex items-center justify-between gap-4">
        <h1 class="text-4xl font-bold text-[#562C15]">My recipes</h1>
        <a routerLink="/recipes/new" class="btn btn-primary">+ New recipe</a>
      </div>
      @if (loading()) { <p aria-live="polite">Loading your recipes…</p> }
      @else if (error()) {
        <div class="alert alert-error" role="alert">{{ error() }}</div>
        <button class="btn mt-3" (click)="load()">Try again</button>
      } @else if (!recipes().length) {
        <p>You haven't published any recipes yet.</p>
      } @else {
        <div class="grid gap-x-4 gap-y-7 sm:grid-cols-2 md:grid-cols-3">
          @for (recipe of recipes(); track recipe.id) {
            <a [routerLink]="['/recipes', recipe.id]" class="block h-full rounded-lg focus-visible:outline focus-visible:outline-primary">
              <app-recipe-card [title]="recipe.title" [imageUrl]="fileUrl(recipe.mainPhoto)"
                [time]="recipe.time | duration" [servings]="recipe.servings" [calories]="recipe.calories ?? null"
                [rating]="recipe.averageRating" />
            </a>
          }
        </div>
      }
    </main>
    <app-toast-container />
  `,
})
export class MyRecipesPageComponent implements OnInit {
  private readonly service = inject(RecipeService);
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly fileUrl = fileUrl;
  ngOnInit(): void { this.load(); }
  protected load(): void {
    this.loading.set(true); this.error.set(null);
    this.service.getMine().subscribe({
      next: (items) => { this.recipes.set(items); this.loading.set(false); },
      error: (err) => { this.error.set(apiErrorMessage(err, 'Could not load your recipes.')); this.loading.set(false); },
    });
  }
}
