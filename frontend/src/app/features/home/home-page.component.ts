import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription } from 'rxjs';
import { RouterLink } from '@angular/router';
import { RecipeService } from '../../core/services/recipe.service';
import { RecipeCardComponent } from '../../shared/components/recipe-card/recipe-card.component';
import { ToastContainerComponent } from '../../shared/components/toast-container/toast-container.component';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';
import { DurationPipe } from '../../shared/pipes/duration.pipe';

const PAGE_SIZE = 6;

type RecipeView = 'popular' | 'newest';

@Component({
  selector: 'app-home-page',
  imports: [RecipeCardComponent, DurationPipe, ToastContainerComponent, RouterLink],
  template: `
    <div class="mx-auto w-full max-w-180 px-4 pt-20 pb-16">
      <section aria-labelledby="recipes-heading">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <h1 id="recipes-heading" class="text-4xl font-bold text-[#562C15]">{{ heading() }}</h1>

          <div class="join" role="group" aria-label="Recipe list">
            <button
              type="button"
              class="btn join-item btn-sm border-0 shadow-none"
              [class]="view() === 'popular' ? activeTab : inactiveTab"
              [attr.aria-pressed]="view() === 'popular'"
              (click)="setView('popular')"
            >
              Popular
            </button>
            <button
              type="button"
              class="btn join-item btn-sm border-0 shadow-none"
              [class]="view() === 'newest' ? activeTab : inactiveTab"
              [attr.aria-pressed]="view() === 'newest'"
              (click)="setView('newest')"
            >
              Newest
            </button>
          </div>
        </div>

        @if (loading()) {
          <div class="mt-6 grid gap-x-4 gap-y-7 sm:grid-cols-2 md:grid-cols-3" aria-busy="true">
            @for (placeholder of placeholders; track placeholder) {
              <div class="skeleton h-85 rounded-[8px]"></div>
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
          <div class="mt-6 grid gap-x-4 gap-y-7 sm:grid-cols-2 md:grid-cols-3">
            @for (recipe of visibleRecipes(); track recipe.id) {
              <a [routerLink]="['/recipes', recipe.id]" class="block h-full">
              <app-recipe-card
                [title]="recipe.title"
                [imageUrl]="recipe.mainPhoto"
                [time]="recipe.time | duration"
                [servings]="recipe.servings"
                [calories]="recipe.calories ?? null"
                [rating]="recipe.averageRating"
              />
              </a>
            }
          </div>

          @if (hasMore()) {
            <button
              type="button"
              class="btn mt-8 h-11 rounded-[8px] border-0 bg-[#B23F15] px-6 text-sm font-bold text-white shadow-[0_3px_0_0_rgba(0,0,0,0.25)] hover:bg-[#9A3612]"
              (click)="showMore()"
            >
              See more
            </button>
          }
        }
      </section>
    </div>

    <app-toast-container />
  `,
})
export class HomePageComponent implements OnInit {
  private readonly recipeService = inject(RecipeService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly activeTab = 'bg-[#B23F15] text-white';
  protected readonly inactiveTab = 'bg-base-100 text-accent hover:bg-base-300';
  protected readonly placeholders = Array.from({ length: PAGE_SIZE }, (_, i) => i);
  // popular recipes (highest average rating in the last month) are the default view
  protected readonly view = signal<RecipeView>('popular');
  protected readonly heading = computed(() =>
    this.view() === 'popular' ? 'Popular recipes' : 'Newest recipes',
  );
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal(false);
  private readonly visibleCount = signal(PAGE_SIZE);
  private request?: Subscription;

  protected readonly visibleRecipes = computed(() => this.recipes().slice(0, this.visibleCount()));
  protected readonly hasMore = computed(() => this.recipes().length > this.visibleCount());

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(false);
    this.visibleCount.set(PAGE_SIZE);

    // cancel the previous request so a slow response cannot overwrite the current view
    this.request?.unsubscribe();
    const recipes$ =
      this.view() === 'popular' ? this.recipeService.getPopular() : this.recipeService.getNewest();

    this.request = recipes$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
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

  protected setView(view: RecipeView): void {
    if (view === this.view()) return;
    this.view.set(view);
    this.load();
  }

  protected showMore(): void {
    this.visibleCount.update((count) => count + PAGE_SIZE);
  }
}
