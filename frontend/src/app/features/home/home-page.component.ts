import { Component, computed, signal } from '@angular/core';
import { RecipeCardComponent } from '../../shared/components/recipe-card/recipe-card.component';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';
import { DurationPipe } from '../../shared/pipes/duration.pipe';

const PAGE_SIZE = 6;

// Temporary sample data, replaced by data from the API in the next commits.
const SAMPLE_RECIPES: RecipeSummary[] = Array.from({ length: 8 }, (_, i) => ({
  id: i + 1,
  title: 'Very epic Stake',
  mainPhoto: 'stake.avif',
  time: 180,
  servings: 6,
  calories: 2130,
  averageRating: 4.5,
}));

@Component({
  selector: 'app-home-page',
  imports: [RecipeCardComponent, DurationPipe],
  template: `
    <div class="mx-auto w-full max-w-180 px-4 py-10">
      <section aria-labelledby="recipes-heading">
        <h1 id="recipes-heading" class="text-3xl font-bold">Popular recipes</h1>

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
      </section>
    </div>
  `,
})
export class HomePageComponent {
  protected readonly recipes = signal<RecipeSummary[]>(SAMPLE_RECIPES);
  private readonly visibleCount = signal(PAGE_SIZE);

  protected readonly visibleRecipes = computed(() => this.recipes().slice(0, this.visibleCount()));
  protected readonly hasMore = computed(() => this.recipes().length > this.visibleCount());

  protected showMore(): void {
    this.visibleCount.update((count) => count + PAGE_SIZE);
  }
}
