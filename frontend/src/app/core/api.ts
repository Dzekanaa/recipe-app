import { HttpErrorResponse } from '@angular/common/http';

export const API_ORIGIN = 'http://localhost:8080';
export const API_URL = `${API_ORIGIN}/api`;

// The backend returns file paths like "/api/files/profile-pictures/x.jpg"; this makes them absolute.
export function fileUrl(path: string | null | undefined): string | null {
  return path ? `${API_ORIGIN}${path}` : null;
}

// Turns an HTTP error into a sentence that can be shown to the user.
// The backend sends { status, message } (see GlobalExceptionHandler).
export function apiErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (!(err instanceof HttpErrorResponse)) return fallback;
  if (err.status === 0) return 'The server is not reachable. Check that the backend is running.';
  if (typeof err.error?.message === 'string') return err.error.message;
  if (err.status === 401) return 'Your session has expired. Please sign in again.';
  if (err.status === 403) return 'You do not have permission to do this.';
  if (err.status === 413) return 'The file is too large. The maximum size is 5 MB.';
  return fallback;
}
