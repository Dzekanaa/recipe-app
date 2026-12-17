import { HttpEventType } from '@angular/common/http';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormArray,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, map, merge, startWith } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  CreateRecipeRequest,
  RecipeDetails,
  GeocodingResult,
  IngredientDetails,
  PHOTO_MAX_BYTES,
  PHOTO_TYPES,
  PREPARATION_TYPES,
  PreparationType,
  RECIPE_LIMITS,
  UNITS,
  UnitOfMeasure,
  VIDEO_MAX_BYTES,
  VIDEO_TYPES,
  requiresDuration,
} from '../../../core/models/recipe.model';
import { LookupService } from '../../../core/services/lookup.service';
import { RecipeService } from '../../../core/services/recipe.service';
import { ToastService } from '../../../core/services/toast.service';
import { FileDropZoneComponent } from '../../../shared/components/file-drop-zone/file-drop-zone.component';
import { notBlank } from '../../../shared/validators/not-blank.validator';
import { stepDurationValidator } from '../../../shared/validators/step-duration.validator';

type IngredientRow = FormGroup<{
  ingredientId: FormControl<number | null>;
  quantity: FormControl<number | null>;
  unit: FormControl<UnitOfMeasure | null>;
}>;

type StepRow = FormGroup<{
  title: FormControl<string>;
  description: FormControl<string>;
  preparationType: FormControl<PreparationType | null>;
  duration: FormControl<number | null>;
}>;

interface MediaFile {
  file: File;
  url: string; // local preview (blob: URL)
}

const L = RECIPE_LIMITS;
const WHOLE_NUMBER = Validators.pattern(/^\d+$/);

// empty is allowed ("salt to taste"), otherwise the quantity must be > 0
function positiveOrEmpty(control: AbstractControl<number | null>): ValidationErrors | null {
  const v = control.value;
  return v === null || v === undefined || v > 0 ? null : { positive: true };
}

// error messages per field, the first matching error is shown
const BASIC_MESSAGES: Record<string, Record<string, string>> = {
  title: {
    required: 'Enter the name of the recipe.',
    maxlength: `The name can have at most ${L.titleMax} characters.`,
  },
  servings: {
    required: 'Enter the number of servings.',
    min: 'A recipe must have at least 1 serving.',
    max: `A recipe can have at most ${L.servingsMax} servings.`,
    pattern: 'Use a whole number.',
  },
  totalTime: {
    required: 'Enter the preparation time.',
    min: 'The preparation time must be at least 1 minute.',
    max: 'The preparation time can be at most 7 days.',
    pattern: 'Use a whole number of minutes.',
  },
  calories: {
    min: 'Calories cannot be negative.',
    max: `At most ${L.caloriesMax} kcal per serving.`,
    pattern: 'Use a whole number.',
  },
  courseTypeId: { required: 'Choose a course type.' },
  mealTypeId: { required: 'Choose a meal type.' },
  dietTypeId: { required: 'Choose a diet type.' },
  story: { maxlength: `The story can have at most ${L.storyMax} characters.` },
};

const INGREDIENT_MESSAGES: Record<string, Record<string, string>> = {
  ingredientId: { required: 'Choose an ingredient.' },
  quantity: { positive: 'Must be greater than 0.' },
  unit: { required: 'Choose a unit.' },
};

const STEP_MESSAGES: Record<string, Record<string, string>> = {
  title: {
    required: 'Enter a short title.',
    maxlength: `At most ${L.stepTitleMax} characters.`,
  },
  description: { maxlength: `At most ${L.stepDescriptionMax} characters.` },
  preparationType: { required: 'Choose the type of the step.' },
  duration: {
    min: 'At least 1 minute.',
    max: 'At most 24 hours (1440 minutes).',
    pattern: 'Use a whole number of minutes.',
  },
};

// /recipes/new: multi-step form Basic info -> Ingredients -> Preparation steps -> Media & origin
@Component({
  selector: 'app-create-recipe-page',
  imports: [ReactiveFormsModule, RouterLink, FileDropZoneComponent],
  templateUrl: './create-recipe-page.component.html',
})
export class CreateRecipePageComponent {
  private readonly recipes = inject(RecipeService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected readonly editId = signal<number | null>(null);
  private readonly toasts = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly lookups = inject(LookupService);

  protected readonly limits = L;
  protected readonly units = UNITS;
  protected readonly preparationTypes = PREPARATION_TYPES;
  protected readonly photoAccept = PHOTO_TYPES.join(',');
  protected readonly videoAccept = VIDEO_TYPES.join(',');
  protected readonly sections = ['Basic info', 'Ingredients', 'Preparation steps', 'Media & origin'];
  protected readonly lookupFields = [
    { key: 'courseTypeId', label: 'Course type', options: this.lookups.courseTypes },
    { key: 'mealTypeId', label: 'Meal type', options: this.lookups.mealTypes },
    { key: 'dietTypeId', label: 'Diet type', options: this.lookups.dietTypes },
  ] as const;

  protected readonly current = signal(0);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly saveError = signal<string | null>(null);
  protected readonly uploadProgress = signal<number | null>(null);

  // ------------------------------------------------------------------- form

  protected readonly form = new FormGroup({
    basic: new FormGroup({
      title: new FormControl('', { nonNullable: true, validators: [notBlank, Validators.maxLength(L.titleMax)] }),
      servings: new FormControl<number | null>(null, [
        Validators.required,
        Validators.min(1),
        Validators.max(L.servingsMax),
        WHOLE_NUMBER,
      ]),
      totalTime: new FormControl<number | null>(null, [
        Validators.required,
        Validators.min(1),
        Validators.max(L.totalTimeMax),
        WHOLE_NUMBER,
      ]),
      calories: new FormControl<number | null>(null, [
        Validators.min(0),
        Validators.max(L.caloriesMax),
        WHOLE_NUMBER,
      ]),
      courseTypeId: new FormControl<number | null>(null, Validators.required),
      mealTypeId: new FormControl<number | null>(null, Validators.required),
      dietTypeId: new FormControl<number | null>(null, Validators.required),
      story: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(L.storyMax)] }),
    }),
    ingredients: new FormArray<IngredientRow>([], [Validators.required, Validators.maxLength(L.ingredientsMax)]),
    steps: new FormArray<StepRow>([], [Validators.required, Validators.maxLength(L.stepsMax)]),
    origin: new FormGroup({
      country: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(L.originMax)] }),
      region: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(L.originMax)] }),
      city: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(L.originMax)] }),
      latitude: new FormControl<number | null>(null),
      longitude: new FormControl<number | null>(null),
    }),
  });

  protected readonly basic = this.form.controls.basic;
  protected readonly ingredientsArray = this.form.controls.ingredients;
  protected readonly stepsArray = this.form.controls.steps;
  protected readonly origin = this.form.controls.origin;

  // signals of the form values, for computed() below
  private readonly ingredientValues = toSignal(
    this.ingredientsArray.valueChanges.pipe(map(() => this.ingredientsArray.getRawValue())),
    { initialValue: [] },
  );
  private readonly stepValues = toSignal(
    this.stepsArray.valueChanges.pipe(map(() => this.stepsArray.getRawValue())),
    { initialValue: [] },
  );
  private readonly originValue = toSignal(
    this.origin.valueChanges.pipe(
      startWith(null),
      map(() => this.origin.getRawValue()),
    ),
    { initialValue: this.origin.getRawValue() },
  );
  protected readonly storyLength = toSignal(
    this.basic.controls.story.valueChanges.pipe(map((v) => v.length)),
    { initialValue: 0 },
  );

  // ------------------------------------------------------------ ingredients

  protected readonly ingredientOptions = signal<IngredientDetails[]>([]);

  // grouped by category for <optgroup>
  protected readonly ingredientGroups = computed(() => {
    const groups = new Map<string, IngredientDetails[]>();
    for (const i of this.ingredientOptions()) {
      groups.set(i.categoryName, [...(groups.get(i.categoryName) ?? []), i]);
    }
    return [...groups]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([category, items]) => ({ category, items }));
  });

  // allergens of all chosen ingredients (the backend calculates the same when saving)
  protected readonly detectedAllergens = computed(() => {
    const byId = new Map(this.ingredientOptions().map((i) => [i.id, i]));
    const allergens = new Set<string>();
    for (const row of this.ingredientValues()) {
      const option = row.ingredientId === null ? undefined : byId.get(row.ingredientId);
      option?.allergens.forEach((a) => allergens.add(a));
    }
    return [...allergens].sort((a, b) => a.localeCompare(b));
  });
  protected readonly hasChosenIngredient = computed(() =>
    this.ingredientValues().some((r) => r.ingredientId !== null),
  );

  // ------------------------------------------------------------------ steps

  protected readonly stepsTotalMinutes = computed(() =>
    this.stepValues().reduce((sum, s) => sum + (Number(s.duration) || 0), 0),
  );

  // ------------------------------------------------------------------ media

  protected readonly mainPhoto = signal<MediaFile | null>(null);
  protected readonly photos = signal<MediaFile[]>([]);
  protected readonly video = signal<MediaFile | null>(null);
  protected readonly mainPhotoError = signal<string | null>(null);
  protected readonly photosError = signal<string | null>(null);
  protected readonly videoError = signal<string | null>(null);
  // "Add a main photo" is shown only after the user tried to continue
  protected readonly mediaTouched = signal(false);

  // ----------------------------------------------------------------- origin

  protected readonly locating = signal(false);
  protected readonly locationResults = signal<GeocodingResult[] | null>(null);
  protected readonly locationError = signal<string | null>(null);
  protected readonly coordinates = computed(() => {
    const o = this.originValue();
    return o.latitude !== null && o.longitude !== null ? { lat: o.latitude, lon: o.longitude } : null;
  });
  protected readonly hasOriginText = computed(() => {
    const o = this.originValue();
    return !!(o.country.trim() || o.region.trim() || o.city.trim());
  });

  constructor() {
    this.lookups.load();
    const routeId = Number(this.route.snapshot.paramMap.get('id'));
    if (Number.isInteger(routeId) && routeId > 0) {
      this.editId.set(routeId);
      this.recipes.getById(routeId).subscribe({
        next: (recipe) => { this.prefill(recipe); this.loading.set(false); },
        error: (err) => { this.loadError.set(apiErrorMessage(err, 'Could not load the recipe.')); this.loading.set(false); },
      });
    }
    this.recipes.getIngredientOptions().subscribe({
      next: (options) => {
        this.ingredientOptions.set(options);
        if (!this.editId()) this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(apiErrorMessage(err, 'Could not load the ingredients.'));
        this.loading.set(false);
      },
    });

    // start with one empty row each, so the user sees what to fill in
    this.addIngredient();
    this.addStep();

    // typing a different place makes the chosen coordinates wrong, so they are cleared
    const o = this.origin.controls;
    merge(o.country.valueChanges, o.region.valueChanges, o.city.valueChanges)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        if (o.latitude.value !== null || o.longitude.value !== null) {
          this.origin.patchValue({ latitude: null, longitude: null });
        }
        this.locationResults.set(null);
        this.locationError.set(null);
      });

    this.destroyRef.onDestroy(() => {
      [this.mainPhoto(), this.video(), ...this.photos()].forEach((m) => m && URL.revokeObjectURL(m.url));
    });
  }

  private prefill(r: RecipeDetails): void {
    this.basic.patchValue({
      title: r.title, servings: r.servings, totalTime: r.totalTime, calories: r.calories,
      courseTypeId: r.courseType.id, mealTypeId: r.mealType.id, dietTypeId: r.dietType.id, story: r.story ?? '',
    });
    this.origin.patchValue({
      country: r.origin?.country ?? '', region: r.origin?.region ?? '', city: r.origin?.city ?? '',
      latitude: r.origin?.latitude ?? null, longitude: r.origin?.longitude ?? null,
    }, { emitEvent: false });
    this.ingredientsArray.clear();
    for (const item of r.ingredients) {
      this.addIngredient();
      this.ingredientsArray.at(this.ingredientsArray.length - 1).patchValue({
        ingredientId: item.ingredientId, quantity: item.quantity, unit: item.unit,
      });
    }
    this.stepsArray.clear();
    for (const step of r.steps) {
      this.addStep();
      this.stepsArray.at(this.stepsArray.length - 1).patchValue({
        title: step.title, description: step.description ?? '',
        preparationType: step.preparationType, duration: step.duration,
      });
    }
  }

  // ============================================================ navigation

  protected goTo(index: number): void {
    if (this.saving() || index === this.current()) return;
    if (index < this.current()) {
      this.current.set(index);
      return;
    }
    // forward only through valid sections
    for (let i = this.current(); i < index; i++) {
      if (this.sectionInvalid(i)) {
        this.touchSection(i);
        this.current.set(i);
        return;
      }
    }
    this.current.set(index);
  }

  protected next(): void {
    const i = this.current();
    this.touchSection(i);
    if (this.sectionInvalid(i)) return;
    this.current.set(i + 1);
    scrollTo({ top: 0, behavior: 'smooth' });
  }

  protected back(): void {
    if (this.current() > 0) this.current.update((i) => i - 1);
  }

  // Enter in a field of an earlier section goes to the next section instead of publishing
  protected onSubmit(): void {
    if (this.current() < this.sections.length - 1) this.next();
    else this.publish();
  }

  protected sectionHasErrors(index: number): boolean {
    const touched = index === 3 ? this.mediaTouched() : this.sectionControl(index).touched;
    return touched && this.sectionInvalid(index);
  }

  private sectionControl(index: number): AbstractControl {
    return [this.basic, this.ingredientsArray, this.stepsArray, this.origin][index];
  }

  private sectionInvalid(index: number): boolean {
    if (index === 3) return this.origin.invalid || (!this.editId() && !this.mainPhoto());
    return this.sectionControl(index).invalid;
  }

  private touchSection(index: number): void {
    this.sectionControl(index).markAllAsTouched();
    if (index === 3) this.mediaTouched.set(true);
  }

  // ================================================================= errors

  protected basicError(field: keyof typeof BASIC_MESSAGES): string | null {
    return errorOf(this.basic.get(field)!, BASIC_MESSAGES[field]);
  }

  protected ingredientError(i: number, field: keyof typeof INGREDIENT_MESSAGES): string | null {
    return errorOf(this.ingredientsArray.at(i).get(field)!, INGREDIENT_MESSAGES[field]);
  }

  protected stepError(i: number, field: keyof typeof STEP_MESSAGES): string | null {
    const row = this.stepsArray.at(i);
    const message = errorOf(row.get(field)!, STEP_MESSAGES[field]);
    if (message || field !== 'duration') return message;
    // the conditional "required" lives on the step group (stepDurationValidator)
    const duration = row.controls.duration;
    return duration.touched && row.hasError('durationRequired') ? 'Enter how many minutes this step takes.' : null;
  }

  protected listError(list: 'ingredients' | 'steps'): string | null {
    const array = list === 'ingredients' ? this.ingredientsArray : this.stepsArray;
    if (!array.touched) return null;
    if (array.hasError('required')) {
      return list === 'ingredients' ? 'Add at least one ingredient.' : 'Add at least one preparation step.';
    }
    if (array.hasError('maxlength')) {
      return `A recipe can have at most ${list === 'ingredients' ? L.ingredientsMax : L.stepsMax} ${list}.`;
    }
    return null;
  }

  // ============================================================ ingredients

  protected addIngredient(): void {
    const row: IngredientRow = new FormGroup({
      ingredientId: new FormControl<number | null>(null, Validators.required),
      quantity: new FormControl<number | null>(null, positiveOrEmpty),
      unit: new FormControl<UnitOfMeasure | null>(null, Validators.required),
    });
    // preselect the ingredient's usual unit, unless the user already picked one
    row.controls.ingredientId.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((id) => {
      const option = this.ingredientOptions().find((i) => i.id === id);
      if (option && !row.controls.unit.dirty) row.controls.unit.setValue(option.defaultUnit);
    });
    this.ingredientsArray.push(row);
  }

  protected removeIngredient(i: number): void {
    this.ingredientsArray.removeAt(i);
    this.ingredientsArray.markAsTouched();
  }

  // the same ingredient cannot be chosen in two rows
  protected isTakenByOtherRow(id: number, rowIndex: number): boolean {
    return this.ingredientValues().some((r, j) => j !== rowIndex && r.ingredientId === id);
  }

  // ================================================================== steps

  protected addStep(): void {
    const row: StepRow = new FormGroup(
      {
        title: new FormControl('', {
          nonNullable: true,
          validators: [notBlank, Validators.maxLength(L.stepTitleMax)],
        }),
        description: new FormControl('', {
          nonNullable: true,
          validators: [Validators.maxLength(L.stepDescriptionMax)],
        }),
        preparationType: new FormControl<PreparationType | null>(null, Validators.required),
        duration: new FormControl<number | null>(null, [
          Validators.min(1),
          Validators.max(L.stepDurationMax),
          WHOLE_NUMBER,
        ]),
      },
      { validators: stepDurationValidator },
    );
    this.stepsArray.push(row);
  }

  protected removeStep(i: number): void {
    this.stepsArray.removeAt(i);
    this.stepsArray.markAsTouched();
  }

  protected moveStep(i: number, direction: -1 | 1): void {
    const target = i + direction;
    if (target < 0 || target >= this.stepsArray.length) return;
    const row = this.stepsArray.at(i);
    this.stepsArray.removeAt(i, { emitEvent: false });
    this.stepsArray.insert(target, row);
  }

  protected needsDuration(i: number): boolean {
    return requiresDuration(this.stepsArray.at(i).controls.preparationType.value);
  }

  // ================================================================== media

  protected onMainPhoto(files: File[]): void {
    const file = files[0];
    if (!file) return;
    const problem = photoProblem(file);
    this.mainPhotoError.set(problem);
    if (problem) return;
    this.revoke(this.mainPhoto());
    this.mainPhoto.set(toMedia(file));
  }

  protected removeMainPhoto(): void {
    this.revoke(this.mainPhoto());
    this.mainPhoto.set(null);
  }

  protected onPhotos(files: File[]): void {
    const problems: string[] = [];
    const accepted: MediaFile[] = [];
    const free = L.additionalPhotosMax - this.photos().length;

    for (const file of files) {
      const problem = photoProblem(file);
      if (problem) problems.push(problem);
      else if (accepted.length < free) accepted.push(toMedia(file));
      else {
        problems.push(`You can add at most ${L.additionalPhotosMax} additional photos.`);
        break;
      }
    }
    this.photos.update((list) => [...list, ...accepted]);
    this.photosError.set(problems.length ? problems.join(' ') : null);
  }

  protected removePhoto(index: number): void {
    this.revoke(this.photos()[index]);
    this.photos.update((list) => list.filter((_, i) => i !== index));
    this.photosError.set(null);
  }

  protected onVideo(files: File[]): void {
    const file = files[0];
    if (!file) return;
    let problem: string | null = null;
    if (!VIDEO_TYPES.includes(file.type)) problem = `"${file.name}" is not an MP4 or WebM video.`;
    else if (file.size > VIDEO_MAX_BYTES) problem = `"${file.name}" is larger than 50 MB.`;
    this.videoError.set(problem);
    if (problem) return;
    this.revoke(this.video());
    this.video.set(toMedia(file));
  }

  protected removeVideo(): void {
    this.revoke(this.video());
    this.video.set(null);
  }

  protected fileSize(bytes: number): string {
    return bytes >= 1024 * 1024 ? `${(bytes / 1024 / 1024).toFixed(1)} MB` : `${Math.ceil(bytes / 1024)} KB`;
  }

  private revoke(media: MediaFile | null | undefined): void {
    if (media) URL.revokeObjectURL(media.url);
  }

  // ================================================================= origin

  protected findLocation(): void {
    if (this.locating()) return;
    const { country, region, city } = this.origin.getRawValue();
    if (!this.hasOriginText()) {
      this.locationError.set('Enter a country, region or city first.');
      return;
    }
    this.locating.set(true);
    this.locationError.set(null);
    this.locationResults.set(null);

    this.recipes
      .geocode({ country, region, city })
      .pipe(finalize(() => this.locating.set(false)))
      .subscribe({
        next: (results) => {
          this.locationResults.set(results);
          if (results.length === 0) {
            this.locationError.set(
              'No place was found. Check the spelling, or publish without a map location.',
            );
          }
        },
        error: (err) => this.locationError.set(apiErrorMessage(err, 'Could not search for the place.')),
      });
  }

  protected chooseLocation(result: GeocodingResult): void {
    const current = this.origin.getRawValue();
    // fill in the names Nominatim knows (e.g. the country when only a city was typed);
    // emitEvent: false so the subscription above does not clear the coordinates again
    this.origin.patchValue(
      {
        country: result.country ?? current.country,
        region: result.region ?? current.region,
        city: result.city ?? current.city,
      },
      { emitEvent: false },
    );
    this.origin.patchValue({ latitude: result.latitude, longitude: result.longitude });
    this.locationResults.set(null);
    this.locationError.set(null);
  }

  protected clearLocation(): void {
    this.origin.patchValue({ latitude: null, longitude: null });
  }

  protected mapLink(lat: number, lon: number): string {
    return `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=10/${lat}/${lon}`;
  }

  // ================================================================ publish

  protected publish(): void {
    if (this.saving()) return;
    for (let i = 0; i < this.sections.length; i++) this.touchSection(i);
    const firstInvalid = this.sections.findIndex((_, i) => this.sectionInvalid(i));
    if (firstInvalid !== -1) { this.current.set(firstInvalid); return; }

    const id = this.editId();
    if (id !== null && !confirm('Save the changes to this recipe?')) return;
    this.saving.set(true);
    this.saveError.set(null);
    if (id !== null) {
      this.recipes.update(id, this.buildRequest()).pipe(finalize(() => this.saving.set(false))).subscribe({
        next: (updated) => {
          this.toasts.success('Recipe updated successfully.');
          this.router.navigate(['/recipes', updated.id]);
        },
        error: (err) => this.saveError.set(apiErrorMessage(err, 'Could not update the recipe.')),
      });
      return;
    }

    this.uploadProgress.set(0);
    this.recipes.create(this.buildRequest(), {
      mainPhoto: this.mainPhoto()!.file,
      photos: this.photos().map((p) => p.file),
      video: this.video()?.file ?? null,
    }).pipe(finalize(() => {
      this.saving.set(false);
      this.uploadProgress.set(null);
    })).subscribe({
      next: (event) => {
        if (event.type === HttpEventType.UploadProgress && event.total) {
          this.uploadProgress.set(Math.round((100 * event.loaded) / event.total));
        } else if (event.type === HttpEventType.Response) {
          this.toasts.success(`"${event.body?.title ?? 'Your recipe'}" was published.`);
          if (event.body) this.router.navigate(['/recipes', event.body.id]);
        }
      },
      error: (err) => this.saveError.set(apiErrorMessage(err, 'Could not publish the recipe.')),
    });
  }

  private buildRequest(): CreateRecipeRequest {
    const b = this.basic.getRawValue();
    const o = this.origin.getRawValue();
    const hasOrigin = [o.country, o.region, o.city].some((v) => v.trim());

    return {
      title: b.title.trim(),
      servings: b.servings!,
      totalTime: b.totalTime!,
      calories: b.calories,
      courseTypeId: b.courseTypeId!,
      mealTypeId: b.mealTypeId!,
      dietTypeId: b.dietTypeId!,
      story: b.story.trim() || null,
      origin: hasOrigin
        ? {
            country: o.country.trim() || null,
            region: o.region.trim() || null,
            city: o.city.trim() || null,
            latitude: o.latitude,
            longitude: o.longitude,
          }
        : null,
      ingredients: this.ingredientsArray.getRawValue().map((r) => ({
        ingredientId: r.ingredientId!,
        quantity: r.quantity,
        unit: r.unit!,
      })),
      steps: this.stepsArray.getRawValue().map((s) => ({
        title: s.title.trim(),
        description: s.description.trim() || null,
        preparationType: s.preparationType!,
        duration: s.duration,
      })),
    };
  }
}

// ------------------------------------------------------------------ helpers

function errorOf(control: AbstractControl, messages: Record<string, string>): string | null {
  if (!control.touched || !control.errors) return null;
  const key = Object.keys(messages).find((k) => control.hasError(k));
  return key ? messages[key] : null;
}

function photoProblem(file: File): string | null {
  if (!PHOTO_TYPES.includes(file.type)) return `"${file.name}" is not a JPG, PNG or WebP picture.`;
  if (file.size > PHOTO_MAX_BYTES) return `"${file.name}" is larger than 5 MB.`;
  return null;
}

function toMedia(file: File): MediaFile {
  return { file, url: URL.createObjectURL(file) };
}
