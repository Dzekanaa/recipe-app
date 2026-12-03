import { HttpEvent, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { isDevMode } from '@angular/core';
import { delay, Observable, of } from 'rxjs';
import { RecipeSummary } from '../../shared/models/recipe-summary.model';

/**
 * Seeded sample recipes for local development, so the home page can be checked before the
 * backend endpoints (GET /recipes/popular, GET /recipes/newest) exist.
 *
 * - Only active in dev mode (`ng serve`), never in a production build.
 * - Set USE_MOCK_RECIPES to false (or remove `mockRecipesInterceptor` from app.config.ts)
 *   once the real endpoints are available.
 */
export const USE_MOCK_RECIPES = true;

type SeededRecipe = RecipeSummary & { daysAgo: number };

// photos live in frontend/public/recipe-photos/<name>.jpg
const photo = (name: string) => `recipe-photos/${name}.jpg`;

const SEEDED_RECIPES: SeededRecipe[] = [
  {
    id: 1,
    title: 'Classic Pancakes',
    mainPhoto: photo('classic-pancakes'),
    time: 40,
    servings: 4,
    calories: 220,
    averageRating: 4.6,
    daysAgo: 30,
  },
  {
    id: 2,
    title: 'Spaghetti Bolognese',
    mainPhoto: photo('spaghetti-bolognese'),
    time: 60,
    servings: 4,
    calories: 650,
    averageRating: 4.8,
    daysAgo: 25,
  },
  {
    id: 3,
    title: 'Chocolate Hazelnut Pancakes',
    mainPhoto: photo('chocolate-hazelnut-pancakes'),
    time: 45,
    servings: 4,
    calories: null,
    averageRating: 4.2,
    daysAgo: 20,
  },
  {
    id: 4,
    title: 'Creamy Mushroom Risotto',
    mainPhoto: photo('mushroom-risotto'),
    time: 50,
    servings: 4,
    calories: 480,
    averageRating: 4.7,
    daysAgo: 14,
  },
  {
    id: 5,
    title: 'Grilled Salmon with Lemon',
    mainPhoto: photo('grilled-salmon'),
    time: 25,
    servings: 2,
    calories: 410,
    averageRating: 4.4,
    daysAgo: 10,
  },
  {
    id: 6,
    title: 'Greek Salad',
    mainPhoto: photo('greek-salad'),
    time: 15,
    servings: 2,
    calories: 190,
    averageRating: 4.1,
    daysAgo: 7,
  },
  {
    id: 7,
    title: 'Tomato Soup',
    mainPhoto: photo('tomato-soup'),
    time: 35,
    servings: 4,
    calories: 160,
    averageRating: 4.0,
    daysAgo: 5,
  },
  {
    id: 8,
    title: 'Beef Burger',
    mainPhoto: photo('beef-burger'),
    time: 30,
    servings: 4,
    calories: 720,
    averageRating: 4.5,
    daysAgo: 3,
  },
  {
    id: 9,
    title: 'Apple Pie',
    mainPhoto: photo('apple-pie'),
    time: 95,
    servings: 8,
    calories: 350,
    averageRating: 4.3,
    daysAgo: 2,
  },
  {
    id: 10,
    title: 'Vegan Chickpea Curry',
    mainPhoto: photo('chickpea-curry'),
    time: 45,
    servings: 4,
    calories: 430,
    averageRating: 4.6,
    daysAgo: 1,
  },
];

const toSummary = (recipe: SeededRecipe): RecipeSummary => ({
  id: recipe.id,
  title: recipe.title,
  mainPhoto: recipe.mainPhoto,
  time: recipe.time,
  servings: recipe.servings,
  calories: recipe.calories,
  averageRating: recipe.averageRating,
});

// highest average rating first
const POPULAR = [...SEEDED_RECIPES]
  .sort((a, b) => b.averageRating - a.averageRating)
  .map(toSummary);

// most recently created first
const NEWEST = [...SEEDED_RECIPES].sort((a, b) => a.daysAgo - b.daysAgo).map(toSummary);

const respond = (body: RecipeSummary[]): Observable<HttpEvent<unknown>> =>
  of(new HttpResponse({ status: 200, body })).pipe(delay(300));

export const mockRecipesInterceptor: HttpInterceptorFn = (req, next) => {
  if (!USE_MOCK_RECIPES || !isDevMode() || req.method !== 'GET') return next(req);

  const path = req.url.split('?')[0];
  if (path.endsWith('/recipes/popular')) return respond(POPULAR);
  if (path.endsWith('/recipes/newest')) return respond(NEWEST);
  return next(req);
};
