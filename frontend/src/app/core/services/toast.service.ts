import { Injectable, signal } from '@angular/core';

export interface Toast {
  type: 'success' | 'error';
  text: string;
}

// App-wide short messages. A message survives navigation, so a page can show
// "Profile updated." and then redirect; <app-toast-container> on the next page displays it.
@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly current = signal<Toast | null>(null);
  private timer?: ReturnType<typeof setTimeout>;

  readonly toast = this.current.asReadonly();

  success(text: string): void {
    this.show({ type: 'success', text });
  }

  error(text: string): void {
    this.show({ type: 'error', text });
  }

  dismiss(): void {
    clearTimeout(this.timer);
    this.current.set(null);
  }

  private show(toast: Toast): void {
    clearTimeout(this.timer);
    this.current.set(toast);
    this.timer = setTimeout(() => this.current.set(null), 4000);
  }
}
