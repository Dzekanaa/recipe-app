import { AbstractControl, ValidationErrors } from '@angular/forms';

// Like Validators.required, but "   " (only spaces) is also invalid.
export function notBlank(control: AbstractControl<string | null>): ValidationErrors | null {
  return control.value?.trim() ? null : { required: true };
}
