import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards/auth.guard';

// /profile            own profile        (signed in)
// /profile/edit       edit own profile   (signed in)
// /profile/:username  anyone's profile   (public)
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
    path: ':username',
    loadComponent: () => import('./profile-page.component').then((m) => m.ProfilePageComponent),
  },
];
