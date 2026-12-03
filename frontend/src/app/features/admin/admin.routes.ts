import { CanMatchFn, Routes } from '@angular/router';
import { isLookupType } from '../../core/models/lookup.model';

// only /admin/course-types, /admin/meal-types, ... are valid
const knownLookupType: CanMatchFn = (_route, segments) => isLookupType(segments[0]?.path ?? '');

export const ADMIN_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./admin-page.component').then((m) => m.AdminPageComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'course-types' },
      {
        path: ':type',
        canMatch: [knownLookupType],
        loadComponent: () =>
          import('./lookup-table/lookup-table.component').then((m) => m.LookupTableComponent),
      },
      { path: '**', redirectTo: 'course-types' },
    ],
  },
];
