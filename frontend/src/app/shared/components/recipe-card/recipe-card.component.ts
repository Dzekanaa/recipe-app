import { Component, input, signal } from '@angular/core';

@Component({
  selector: 'app-recipe-card',
  host: { class: 'block h-full' },
  template: `
    <article class="h-full rounded-[8px] bg-base-100 p-4 shadow-[0_4px_0_0_#C5B7A3]">
      <div class="relative">
        @if (imageUrl() && !imageFailed()) {
          <img
            [src]="imageUrl()"
            [alt]="title()"
            (error)="imageFailed.set(true)"
            class="aspect-[5/6] w-full rounded-[8px] object-cover"
          />
        } @else {
          <div
            class="flex aspect-[5/6] w-full items-center justify-center rounded-[8px] bg-base-300"
          >
            <img src="logo.svg" alt="" class="h-12 w-12 opacity-40" />
          </div>
        }
        @if (rating(); as value) {
          <span
            class="absolute top-2 left-2 rounded-full bg-base-100/90 px-2 py-0.5 text-xs font-bold text-secondary shadow-sm"
            [attr.aria-label]="'Average rating ' + value.toFixed(1)"
          >
            ★ {{ value.toFixed(1) }}
          </span>
        }
      </div>
      <div class="px-1 pt-3 pb-1">
        <h3 class="text-xl font-bold text-accent">{{ title() }}</h3>
        <p class="mt-1.5 text-[13px] font-semibold text-secondary">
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
  protected readonly imageFailed = signal(false);
}
