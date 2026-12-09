import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, map } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  CATEGORY_NAME_MAX_LENGTH,
  EXPLANATION_MAX_LENGTH,
  IngredientOption,
} from '../../../core/models/category-request.model';
import { ToastService } from '../../../core/services/toast.service';
import { notBlank } from '../../../shared/validators/not-blank.validator';
import { CategoryRequestService } from './category-request.service';
import { LookupService } from '../../../core/services/lookup.service';

type Field = 'ingredientId' | 'suggestedCategoryName' | 'explanation';

// /profile/request-category: ask the administrators for a new ingredient category
@Component({
  selector: 'app-category-request-page',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './category-request-page.component.html',
})
export class CategoryRequestPageComponent {
  private readonly api = inject(CategoryRequestService);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);
  private readonly lookups = inject(LookupService);

  protected readonly nameMax = CATEGORY_NAME_MAX_LENGTH;
  protected readonly explanationMax = EXPLANATION_MAX_LENGTH;

  protected readonly ingredients = signal<IngredientOption[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly saveError = signal<string | null>(null);

  protected readonly form = new FormGroup({
    ingredientId: new FormControl<number | null>(null, { validators: [Validators.required] }),
    suggestedCategoryName: new FormControl('', {
      nonNullable: true,
      validators: [notBlank, Validators.maxLength(CATEGORY_NAME_MAX_LENGTH)],
    }),
    explanation: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(EXPLANATION_MAX_LENGTH)],
    }),
  });

  private readonly ingredientId = toSignal(this.form.controls.ingredientId.valueChanges, {
    initialValue: null,
  });
  // shows "Currently in: Dairy" under the dropdown
  protected readonly selected = computed(
    () => this.ingredients().find((i) => i.id === this.ingredientId()) ?? null,
  );
  protected readonly explanationLength = toSignal(
    this.form.controls.explanation.valueChanges.pipe(map((v) => v.length)),
    { initialValue: 0 },
  );
  private readonly nameValue = toSignal(this.form.controls.suggestedCategoryName.valueChanges, {
    initialValue: '',
  });
  // existing category with the same or an almost identical name, shown while typing
  // exact = same name ignoring case (red), otherwise only similar (yellow)
  protected readonly similarCategory = computed<{ name: string; exact: boolean } | null>(() => {
    const name = this.nameValue().trim().replace(/\s+/g, ' ').toLowerCase();
    if (!name) return null;
    const categories = this.lookups.ingredientCategories();

    const exact = categories.find((c) => c.name.toLowerCase() === name);
    if (exact) return { name: exact.name, exact: true };

    if (name.length < 3) return null;
    const similar = categories.find((c) => {
      const existing = c.name.toLowerCase();
      const maxDistance = Math.min(name.length, existing.length) <= 5 ? 1 : 2;
      return levenshtein(name, existing) <= maxDistance;
    });
    return similar ? { name: similar.name, exact: false } : null;
  });
  

  constructor() {
    this.lookups.load();
    this.api.getIngredients().subscribe({
      next: (list) => {
        this.ingredients.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(apiErrorMessage(err, 'Could not load the ingredients.'));
        this.loading.set(false);
      },
    });
  }

  protected fieldError(field: Field): string | null {
    const control = this.form.controls[field];
    if (!control.touched || control.valid) return null;
    if (control.hasError('required')) {
      return field === 'ingredientId' ? 'Choose the ingredient.' : 'Enter the name of the new category.';
    }
    if (control.hasError('maxlength')) {
      return field === 'explanation'
        ? `The explanation can have at most ${EXPLANATION_MAX_LENGTH} characters.`
        : `The category name can have at most ${CATEGORY_NAME_MAX_LENGTH} characters.`;
    }
    return null;
  }

  protected submit(): void {
    if (this.saving()) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const { ingredientId, suggestedCategoryName, explanation } = this.form.getRawValue();
    this.saving.set(true);
    this.saveError.set(null);

    this.api
      .submit({
        ingredientId: ingredientId!,
        suggestedCategoryName: suggestedCategoryName.trim().replace(/\s+/g, ' '),
        explanation: explanation.trim() || null,
      })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: () => {
          this.toasts.success('Your request was sent to the administrators.');
          this.router.navigate(['/profile']);
        },
        error: (err) => this.saveError.set(apiErrorMessage(err, 'Could not send the request.')),
      });
  }
}

// number of single-letter edits (insert, delete, replace) that turn a into b
function levenshtein(a: string, b: string): number {
  let prev = Array.from({ length: b.length + 1 }, (_, j) => j);
  for (let i = 1; i <= a.length; i++) {
    const curr = [i];
    for (let j = 1; j <= b.length; j++) {
      curr[j] = Math.min(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    }
    prev = curr;
  }
  return prev[b.length];
}