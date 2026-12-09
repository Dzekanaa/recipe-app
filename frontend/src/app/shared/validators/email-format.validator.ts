import { AbstractControl, ValidationErrors } from '@angular/forms';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

// Stricter than Validators.email: the domain needs a dot and an ending ("ana@mail" is rejected).
// An empty value is left to Validators.required. Keep in sync with RegisterRequest (backend).
export function emailFormat(control: AbstractControl<string | null>): ValidationErrors | null {
  const value = control.value?.trim();
  if (!value) return null;
  return EMAIL_PATTERN.test(value) ? null : { emailFormat: true };
}
