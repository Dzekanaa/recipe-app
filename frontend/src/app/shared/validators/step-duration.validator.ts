import { AbstractControl, ValidationErrors } from '@angular/forms';
import { PreparationType, requiresDuration } from '../../core/models/recipe.model';

// Group validator for one preparation step ({ preparationType, duration, ... }).
// The duration is required only for step types that need it (all heat treatments);
// for "No heat" and "Other" it may stay empty.
// The error is set on the group, so it is re-checked whenever the type OR the duration changes.
export function stepDurationValidator(group: AbstractControl): ValidationErrors | null {
  const type = group.get('preparationType')?.value as PreparationType | null;
  const duration = group.get('duration')?.value as number | string | null | undefined;
  if (!requiresDuration(type)) return null;
  return duration === null || duration === undefined || duration === '' ? { durationRequired: true } : null;
}
