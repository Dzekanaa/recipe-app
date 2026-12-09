import { AbstractControl, ValidationErrors } from '@angular/forms';

const USERNAME_PATTERN = /^[A-Za-z0-9_.-]{3,30}$/;

export const USERNAME_RULES_MESSAGE =
  'Username must have 3-30 characters: letters, digits, dot, underscore or hyphen.';

// An empty value is left to notBlank. Keep in sync with RegisterRequest (backend).
export function usernameFormat(control: AbstractControl<string | null>): ValidationErrors | null {
  const value = control.value;
  if (!value?.trim()) return null;
  return USERNAME_PATTERN.test(value) ? null : { usernameFormat: true };
}
