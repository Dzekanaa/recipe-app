import { Component, input } from '@angular/core';

@Component({
  selector: 'app-recipe-card',
  template: `
    <article class="rounded-[8px] bg-base-100 p-4 shadow-md">
      @if (imageUrl()) {
        <img
          [src]="imageUrl()"
          [alt]="title()"
          class="aspect-[7/8] w-full rounded-[8px] object-cover"
        />
      } @else {
        <div class="flex aspect-[7/8] w-full items-center justify-center rounded-[8px] bg-base-300">
          <img src="logo.svg" alt="" class="h-12 w-12 opacity-40" />
        </div>
      }
      <div class="px-3 pt-3 pb-2">
        <div class="flex items-start justify-between gap-2">
          <h3 class="text-2xl font-bold text-base-content">{{ title() }}</h3>
          @if (rating(); as value) {
            <span class="mt-1 shrink-0 text-sm font-semibold text-secondary">
              ★ {{ value.toFixed(1) }}
            </span>
          }
        </div>
        <p class="mt-2 text-sm font-semibold text-secondary">
          {{ time() }} | {{ servings() }} servings
          @if (calories() !== null) {
            | {{ calories() }} kcal
          }
        </p>
      </div>
    </article>
  `,
})
export class RecipeCardComponent {
  readonly title = input.required<string>();
  readonly imageUrl = input<string | null>(null);
  readonly time = input.required<string>();
  readonly servings = input.required<number>();
  readonly calories = input<number | null>(null);
  readonly rating = input<number | null>(null);
}
