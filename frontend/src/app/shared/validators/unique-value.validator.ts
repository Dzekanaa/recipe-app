import { AbstractControl, AsyncValidatorFn, ValidationErrors } from '@angular/forms';
import { Observable, catchError, map, of, switchMap, timer } from 'rxjs';

const DEBOUNCE_MS = 400;

/**
 * Async validator that asks the server whether a value is still free.
 *
 * - `isAvailable` returns true when the value can be used.
 * - Angular cancels the previous check when the value changes again, so `timer` works as a
 *   debounce: nothing is sent until the user stops typing for a moment.
 * - Runs only when the synchronous validators pass (Angular default).
 * - If the server cannot be reached the value is not blamed (the submit shows the real error).
 */
export function uniqueValue(
  isAvailable: (value: string) => Observable<boolean>,
  errorKey: string,
): AsyncValidatorFn {
  return (control: AbstractControl): Observable<ValidationErrors | null> => {
    const value = String(control.value ?? '').trim();
    if (!value) return of(null);

    return timer(DEBOUNCE_MS).pipe(
      switchMap(() => isAvailable(value)),
      map((available) => (available ? null : { [errorKey]: true })),
      catchError(() => of(null)),
    );
  };
}
