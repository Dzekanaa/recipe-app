import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards/auth.guard';

export const RECIPES_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./recipes-page.component').then((m) => m.RecipesPageComponent),
  },
  {
    path: 'mine',
    title: 'My recipes',
    canActivate: [authGuard],
    loadComponent: () => import('./my-recipes-page.component').then((m) => m.MyRecipesPageComponent),
  },
  {
    path: 'new',
    title: 'New recipe',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./create-recipe/create-recipe-page.component').then((m) => m.CreateRecipePageComponent),
  },
  {
    path: ':id/edit',
    title: 'Edit recipe',
    canActivate: [authGuard],
    loadComponent: () => import('./create-recipe/create-recipe-page.component').then((m) => m.CreateRecipePageComponent),
  },
  {
    path: ':id',
    title: 'Recipe details',
    loadComponent: () => import('./recipe-details-page.component').then((m) => m.RecipeDetailsPageComponent),
  },
];
