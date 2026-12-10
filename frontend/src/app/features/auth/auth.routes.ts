import { Routes } from '@angular/router';

export const AUTH_ROUTES: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./login-page.component').then((m) => m.LoginPageComponent),
  },
  {
    path: 'register',
    loadComponent: () => import('./register-page.component').then((m) => m.RegisterPageComponent),
  },
  {
    path: 'activate',
    loadComponent: () => import('./activate-page.component').then((m) => m.ActivatePageComponent),
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./forgot-password-page.component').then((m) => m.ForgotPasswordPageComponent),
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./reset-password-page.component').then((m) => m.ResetPasswordPageComponent),
  },
];
