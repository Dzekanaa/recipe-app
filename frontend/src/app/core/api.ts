import { HttpErrorResponse } from '@angular/common/http';

export const API_URL = 'http://localhost:8080/api';

// Turns an HTTP error into a sentence that can be shown to the user.
// The backend sends { status, message } (see GlobalExceptionHandler).
export function apiErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (!(err instanceof HttpErrorResponse)) return fallback;
  if (err.status === 0) return 'The server is not reachable. Check that the backend is running.';
  if (typeof err.error?.message === 'string') return err.error.message;
  if (err.status === 401) return 'Your session has expired. Please sign in again.';
  if (err.status === 403) return 'You do not have permission to do this.';
  return fallback;
}
