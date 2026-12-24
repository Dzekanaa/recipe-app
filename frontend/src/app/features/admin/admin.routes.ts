import { CanMatchFn, Routes } from '@angular/router';
import { isLookupType } from '../../core/models/lookup.model';

// only /admin/course-types, /admin/meal-types, ... are valid lookup pages
const knownLookupType: CanMatchFn = (_route, segments) => isLookupType(segments[0]?.path ?? '');

// The whole /admin area is protected by authGuard + adminGuard in app.routes.ts.
export const ADMIN_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./admin-page.component').then((m) => m.AdminPageComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'course-types' },
      {
        path: 'users',
        loadComponent: () => import('./users/admin-users.component').then((m) => m.AdminUsersComponent),
      },
      {
        path: 'category-requests',
        loadComponent: () =>
          import('./category-requests/admin-category-requests.component').then(
            (m) => m.AdminCategoryRequestsComponent,
          ),
      },
      {
        path: 'reports',
        loadComponent: () =>
          import('./reports/admin-reports.component').then((m) => m.AdminReportsComponent),
      },
      {
        path: 'reports/:id',
        loadComponent: () =>
          import('./reports/admin-report-details.component').then((m) => m.AdminReportDetailsComponent),
      },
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
