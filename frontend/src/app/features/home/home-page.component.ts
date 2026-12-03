import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RecipeService } from '../../core/services/recipe.service';
import { RecipeCardComponent } from '../../shared/components/recipe-card/recipe-card.component';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';
import { DurationPipe } from '../../shared/pipes/duration.pipe';

const PAGE_SIZE = 6;

@Component({
  selector: 'app-home-page',
  imports: [RecipeCardComponent, DurationPipe],
  template: `
    <div class="mx-auto w-full max-w-180 px-4 py-10">
      <section aria-labelledby="recipes-heading">
        <h1 id="recipes-heading" class="text-3xl font-bold">Newest recipes</h1>

        @if (loading()) {
          <div class="mt-4 grid gap-4 sm:grid-cols-2 md:grid-cols-3" aria-busy="true">
            @for (placeholder of placeholders; track placeholder) {
              <div class="skeleton h-72 rounded-[8px]"></div>
            }
          </div>
        } @else if (error()) {
          <div class="alert alert-error mt-4" role="alert">
            <span>Recipes could not be loaded.</span>
            <button type="button" class="btn btn-sm" (click)="load()">Try again</button>
          </div>
        } @else if (recipes().length === 0) {
          <p class="mt-4">There are no recipes yet.</p>
        } @else {
          <div class="mt-4 grid gap-4 sm:grid-cols-2 md:grid-cols-3">
            @for (recipe of visibleRecipes(); track recipe.id) {
              <app-recipe-card
                [title]="recipe.title"
                [imageUrl]="recipe.mainPhoto"
                [time]="recipe.time | duration"
                [servings]="recipe.servings"
                [calories]="recipe.calories ?? null"
                [rating]="recipe.averageRating"
              />
            }
          </div>

          @if (hasMore()) {
            <button type="button" class="btn btn-primary btn-sm mt-4" (click)="showMore()">
              See more
            </button>
          }
        }
      </section>
    </div>
  `,
})
export class HomePageComponent implements OnInit {
  private readonly recipeService = inject(RecipeService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly placeholders = Array.from({ length: PAGE_SIZE }, (_, i) => i);
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly visibleCount = signal(PAGE_SIZE);

  protected readonly visibleRecipes = computed(() => this.recipes().slice(0, this.visibleCount()));
  protected readonly hasMore = computed(() => this.recipes().length > this.visibleCount());

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(false);
    this.visibleCount.set(PAGE_SIZE);

    this.recipeService
      .getNewest()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (recipes) => {
          this.recipes.set(recipes);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }

  protected showMore(): void {
    this.visibleCount.update((count) => count + PAGE_SIZE);
  }
}
