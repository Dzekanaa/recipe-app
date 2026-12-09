import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { API_URL } from '../api';
import { AuthService } from '../services/auth.service';

// Adds "Authorization: Bearer <token>" to every request to our backend.
// If the backend answers 401 (token expired or invalid), the user is sent to the login page.
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.getToken();

  // the login request must not carry an old token, and a wrong password (401) must not
  // be treated as an expired session - the login page shows the message instead
  const isLogin = req.url === `${API_URL}/auth/login`;
  if (!token || !req.url.startsWith(API_URL) || isLogin) return next(req);

  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse && err.status === 401) {
        auth.logout();
        router.navigate(['/auth/login'], { queryParams: { returnUrl: router.url } });
      }
      return throwError(() => err);
    }),
  );
};
