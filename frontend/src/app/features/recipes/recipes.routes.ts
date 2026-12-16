import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards/auth.guard';

export const RECIPES_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./recipes-page.component').then((m) => m.RecipesPageComponent),
  },
  {
    path: 'new',
    title: 'New recipe',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./create-recipe/create-recipe-page.component').then((m) => m.CreateRecipePageComponent),
  },
];
