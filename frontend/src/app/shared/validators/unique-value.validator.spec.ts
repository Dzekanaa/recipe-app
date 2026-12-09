import { FormControl, ValidationErrors } from '@angular/forms';
import { Observable, firstValueFrom, of, throwError } from 'rxjs';
import { uniqueValue } from './unique-value.validator';

describe('uniqueValue', () => {
  it('returns no error when the value is available', async () => {
    const validator = uniqueValue(() => of(true), 'usernameTaken');
    const result = validator(new FormControl('zoki'));
    expect(await firstValueFrom(result as Observable<ValidationErrors | null>)).toBeNull();
  });

  it('returns the error key when the value is taken', async () => {
    const validator = uniqueValue(() => of(false), 'usernameTaken');
    const result = validator(new FormControl('zoki'));
    expect(await firstValueFrom(result as Observable<ValidationErrors | null>)).toEqual({ usernameTaken: true });
  });

  it('does not blame the value when the server cannot be reached', async () => {
    const validator = uniqueValue(() => throwError(() => new Error('offline')), 'usernameTaken');
    const result = validator(new FormControl('zoki'));
    expect(await firstValueFrom(result as Observable<ValidationErrors | null>)).toBeNull();
  });

  it('does not call the server for an empty value', async () => {
    let calls = 0;
    const validator = uniqueValue(() => {
      calls++;
      return of(true);
    }, 'usernameTaken');
    const result = validator(new FormControl('   '));
    expect(await firstValueFrom(result as Observable<ValidationErrors | null>)).toBeNull();
    expect(calls).toBe(0);
  });
});
