import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards/auth.guard';

// /profile                   own profile                     (signed in)
// /profile/edit              edit own profile                (signed in)
// /profile/request-category  ask for a new ingredient category (signed in)
// /profile/reports           own reports and their status    (signed in)
// /profile/:username         anyone's profile                (public)
// fixed paths must stay above ':username', otherwise they would be read as usernames
export const PROFILE_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    canActivate: [authGuard],
    loadComponent: () => import('./profile-page.component').then((m) => m.ProfilePageComponent),
  },
  {
    path: 'edit',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./edit-profile/edit-profile.component').then((m) => m.EditProfileComponent),
  },
  {
    path: 'request-category',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./category-request/category-request-page.component').then(
        (m) => m.CategoryRequestPageComponent,
      ),
  },
  {
    path: 'reports',
    title: 'My reports',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./my-reports/my-reports-page.component').then((m) => m.MyReportsPageComponent),
  },
  {
    path: ':username',
    loadComponent: () => import('./profile-page.component').then((m) => m.ProfilePageComponent),
  },
];
