import { AbstractControl, ValidationErrors } from '@angular/forms';

// 8-72 characters (bcrypt ignores everything after 72 bytes), at least one lower case letter,
// one upper case letter and one digit, only standard keyboard characters.
// An empty value is left to Validators.required. Keep in sync with RegisterRequest (backend).
const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[\x20-\x7E]{8,72}$/;

export const PASSWORD_RULES_MESSAGE =
  'Use 8-72 characters with an uppercase letter, a lowercase letter and a digit.';

export function passwordCriteria(control: AbstractControl<string | null>): ValidationErrors | null {
  const value = control.value;
  if (!value) return null;
  return PASSWORD_PATTERN.test(value) ? null : { passwordCriteria: true };
}
