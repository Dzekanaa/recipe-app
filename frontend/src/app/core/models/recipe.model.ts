import { LookupItem } from './lookup.model';

// ------------------------------------------------------------------ enums
// Same values as the backend enums UnitOfMeasure and PreparationType.

export type UnitOfMeasure = 'G' | 'KG' | 'ML' | 'L' | 'TSP' | 'TBSP' | 'PIECE';

export const UNITS: readonly { value: UnitOfMeasure; label: string }[] = [
  { value: 'G', label: 'g' },
  { value: 'KG', label: 'kg' },
  { value: 'ML', label: 'ml' },
  { value: 'L', label: 'l' },
  { value: 'TSP', label: 'tsp' },
  { value: 'TBSP', label: 'tbsp' },
  { value: 'PIECE', label: 'pcs' },
];

export type PreparationType =
  | 'COOK'
  | 'BAKE'
  | 'FRY'
  | 'STEW'
  | 'GRILL'
  | 'BREADED_FRY'
  | 'STEAM'
  | 'NO_HEAT'
  | 'OTHER';

export const PREPARATION_TYPES: readonly { value: PreparationType; label: string }[] = [
  { value: 'COOK', label: 'Cooking' },
  { value: 'BAKE', label: 'Baking' },
  { value: 'FRY', label: 'Frying' },
  { value: 'BREADED_FRY', label: 'Breaded frying' },
  { value: 'STEW', label: 'Stewing' },
  { value: 'GRILL', label: 'Grilling' },
  { value: 'STEAM', label: 'Steaming' },
  { value: 'NO_HEAT', label: 'No heat (mixing, chilling, serving…)' },
  { value: 'OTHER', label: 'Other' },
];

// Every heat treatment needs a duration; "No heat" and "Other" may have none.
// Must match PreparationType.requiresDuration() on the backend.
export function requiresDuration(type: PreparationType | null | undefined): boolean {
  return !!type && type !== 'NO_HEAT' && type !== 'OTHER';
}

// ----------------------------------------------------------------- limits
// Same limits as CreateRecipeRequest / RecipeMediaStorage on the backend.

export const RECIPE_LIMITS = {
  titleMax: 150,
  servingsMax: 100,
  totalTimeMax: 10080, // 7 days in minutes
  caloriesMax: 10000,
  storyMax: 5000,
  originMax: 100,
  ingredientsMax: 50,
  stepsMax: 50,
  stepTitleMax: 150,
  stepDescriptionMax: 2000,
  stepDurationMax: 1440, // 24 hours
  additionalPhotosMax: 10,
} as const;

export const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
export const PHOTO_MAX_BYTES = 5 * 1024 * 1024;
export const VIDEO_TYPES = ['video/mp4', 'video/webm'];
export const VIDEO_MAX_BYTES = 50 * 1024 * 1024;

// ------------------------------------------------------------------- API

// GET /api/ingredients/details
export interface IngredientDetails {
  id: number;
  name: string;
  categoryName: string;
  defaultUnit: UnitOfMeasure;
  allergens: string[];
}

// GET /api/geocoding/search
export interface GeocodingResult {
  displayName: string;
  country: string | null;
  region: string | null;
  city: string | null;
  latitude: number;
  longitude: number;
}

export interface OriginRequest {
  country: string | null;
  region: string | null;
  city: string | null;
  latitude: number | null;
  longitude: number | null;
}

// JSON part "recipe" of POST /api/recipes
export interface CreateRecipeRequest {
  title: string;
  servings: number;
  totalTime: number;
  calories: number | null;
  courseTypeId: number;
  mealTypeId: number;
  dietTypeId: number;
  story: string | null;
  origin: OriginRequest | null;
  ingredients: { ingredientId: number; quantity: number | null; unit: UnitOfMeasure }[];
  steps: {
    title: string;
    description: string | null;
    preparationType: PreparationType;
    duration: number | null;
  }[];
}

export interface RecipeFiles {
  mainPhoto: File;
  photos: File[];
  video: File | null;
}

// POST /api/recipes, GET /api/recipes/{id}
export interface RecipeDetails {
  id: number;
  title: string;
  courseType: LookupItem;
  mealType: LookupItem;
  dietType: LookupItem;
  servings: number;
  totalTime: number;
  calories: number | null;
  story: string | null;
  mainPhotoUrl: string | null;
  photoUrls: string[];
  videoUrl: string | null;
  origin: OriginRequest | null;
  authorRegion: { code: string | null; country: string; name: string } | null;
  author: { id: number; username: string } | null;
  createdAt: string;
  ingredients: { ingredientId: number; name: string; quantity: number | null; unit: UnitOfMeasure }[];
  steps: {
    stepNumber: number;
    title: string;
    description: string | null;
    preparationType: PreparationType;
    duration: number | null;
  }[];
  allergens: string[];
}
