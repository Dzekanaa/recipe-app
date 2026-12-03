export type LookupType =
  | 'course-types'
  | 'meal-types'
  | 'diet-types'
  | 'ingredient-categories'
  | 'allergens';

export interface LookupTypeConfig {
  type: LookupType;
  title: string; // tab title
  singular: string; // used in sentences: "Add course type"
  plural: string; // "No course types yet."
}

export const LOOKUP_TYPES: readonly LookupTypeConfig[] = [
  { type: 'course-types', title: 'Course types', singular: 'course type', plural: 'course types' },
  { type: 'meal-types', title: 'Meal types', singular: 'meal type', plural: 'meal types' },
  { type: 'diet-types', title: 'Diet types', singular: 'diet type', plural: 'diet types' },
  {
    type: 'ingredient-categories',
    title: 'Ingredient categories',
    singular: 'ingredient category',
    plural: 'ingredient categories',
  },
  { type: 'allergens', title: 'Allergens', singular: 'allergen', plural: 'allergens' },
];

export function isLookupType(value: string): value is LookupType {
  return LOOKUP_TYPES.some((t) => t.type === value);
}

export function lookupConfig(type: LookupType): LookupTypeConfig {
  return LOOKUP_TYPES.find((t) => t.type === type)!;
}

export interface LookupItem {
  id: number;
  name: string;
}

export interface AdminLookupItem extends LookupItem {
  usageCount: number;
  usedBy: string | null; // "3 recipes"
  inUseReason: string | null; // why it cannot be deleted, null if it can
}

// GET /api/lookups
export interface Lookups {
  courseTypes: LookupItem[];
  mealTypes: LookupItem[];
  dietTypes: LookupItem[];
  ingredientCategories: LookupItem[];
  allergens: LookupItem[];
}
