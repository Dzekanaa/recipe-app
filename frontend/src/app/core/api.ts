import { HttpErrorResponse } from '@angular/common/http';

export const API_ORIGIN = 'http://localhost:8080';
export const API_URL = `${API_ORIGIN}/api`;

// The backend returns file paths like "/api/files/profile-pictures/x.jpg"; this makes them absolute.
// Absolute URLs (e.g. seeded recipe photos) are returned unchanged.
export function fileUrl(path: string | null | undefined): string | null {
  if (!path) return null;
  return /^https?:\/\//i.test(path) ? path : `${API_ORIGIN}${path}`;
}

// Turns an HTTP error into a sentence that can be shown to the user.
// The backend sends { status, message } (see GlobalExceptionHandler).
export function apiErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (!(err instanceof HttpErrorResponse)) return fallback;
  if (err.status === 0) return 'The server is not reachable. Check that the backend is running.';
  if (typeof err.error?.message === 'string') return err.error.message;
  if (err.status === 401) return 'Your session has expired. Please sign in again.';
  if (err.status === 403) return 'You do not have permission to do this.';
  if (err.status === 413) return 'The upload is too large. Pictures can have at most 5 MB and a video at most 50 MB.';
  return fallback;
}
