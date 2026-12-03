/** Recipe data needed by recipe cards (home page lists, search results, favorites...). */
export interface RecipeSummary {
  id: number;
  title: string;
  mainPhoto: string | null;
  /** Total preparation time in minutes. */
  time: number;
  servings: number;
  calories?: number | null;
  averageRating: number;
}
