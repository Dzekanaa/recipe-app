import { Component, inject } from '@angular/core';
import { ToastService } from '../../../core/services/toast.service';

// Put <app-toast-container /> once in a page (or in the app layout to use it everywhere).
@Component({
  selector: 'app-toast-container',
  template: `
    @if (toasts.toast(); as t) {
      <div class="toast toast-end z-50" [attr.role]="t.type === 'error' ? 'alert' : 'status'">
        <div class="alert shadow-lg" [class.alert-success]="t.type === 'success'" [class.alert-error]="t.type === 'error'">
          <span>{{ t.text }}</span>
          <button type="button" class="btn btn-ghost btn-xs" aria-label="Close" (click)="toasts.dismiss()">✕</button>
        </div>
      </div>
    }
  `,
})
export class ToastContainerComponent {
  protected readonly toasts = inject(ToastService);
}
