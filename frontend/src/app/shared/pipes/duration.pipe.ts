import { Pipe, PipeTransform } from '@angular/core';

/** Formats minutes as a short duration: 45 -> "45min", 180 -> "3h", 90 -> "1h 30min". */
@Pipe({ name: 'duration' })
export class DurationPipe implements PipeTransform {
  transform(minutes: number): string {
    const total = Math.max(0, Math.round(minutes));
    const hours = Math.floor(total / 60);
    const rest = total % 60;
    if (hours === 0) return `${rest}min`;
    return rest === 0 ? `${hours}h` : `${hours}h ${rest}min`;
  }
}
