import { FormControl, FormGroup } from '@angular/forms';
import { PreparationType } from '../../core/models/recipe.model';
import { stepDurationValidator } from './step-duration.validator';

function step(type: PreparationType | null, duration: number | null) {
  return new FormGroup(
    {
      preparationType: new FormControl<PreparationType | null>(type),
      duration: new FormControl<number | null>(duration),
    },
    { validators: stepDurationValidator },
  );
}

describe('stepDurationValidator', () => {
  it('requires a duration for heat treatments', () => {
    expect(step('FRY', null).hasError('durationRequired')).toBe(true);
    expect(step('BAKE', null).hasError('durationRequired')).toBe(true);
  });

  it('accepts a heat treatment with a duration', () => {
    expect(step('COOK', 10).valid).toBe(true);
  });

  it('does not require a duration for "No heat" and "Other"', () => {
    expect(step('NO_HEAT', null).valid).toBe(true);
    expect(step('OTHER', null).valid).toBe(true);
  });

  it('does not complain before a type is chosen', () => {
    expect(step(null, null).hasError('durationRequired')).toBe(false);
  });

  it('re-validates when the type changes', () => {
    const group = step('NO_HEAT', null);
    group.controls.preparationType.setValue('GRILL');
    expect(group.hasError('durationRequired')).toBe(true);
    group.controls.duration.setValue(15);
    expect(group.valid).toBe(true);
  });
});
