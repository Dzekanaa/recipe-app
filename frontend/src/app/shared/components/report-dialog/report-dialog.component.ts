import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize, map } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  COMPLAINT_EXPLANATION_MAX_LENGTH,
  COMPLAINT_REASONS,
  ComplaintReason,
  ComplaintType,
} from '../../../core/models/complaint.model';
import { ComplaintService } from '../../../core/services/complaint.service';
import { ToastService } from '../../../core/services/toast.service';

// Popup form for reporting any content. It opens as soon as it is rendered:
//   @if (reporting()) {
//     <app-report-dialog type="RECIPE" [targetId]="r.id" [targetTitle]="r.title" (closed)="reporting.set(false)" />
//   }
// The page also needs <app-toast-container /> for the success message.
@Component({
  selector: 'app-report-dialog',
  imports: [ReactiveFormsModule],
  templateUrl: './report-dialog.component.html',
})
export class ReportDialogComponent {
  readonly type = input.required<ComplaintType>();
  readonly targetId = input.required<number>();
  readonly targetTitle = input.required<string>();
  // after sending and after cancelling
  readonly closed = output<void>();

  private readonly api = inject(ComplaintService);
  private readonly toasts = inject(ToastService);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  protected readonly reasons = COMPLAINT_REASONS;
  protected readonly explanationMax = COMPLAINT_EXPLANATION_MAX_LENGTH;
  protected readonly targetLabel = computed(() => (this.type() === 'RECIPE' ? 'recipe' : 'comment'));
  protected readonly saving = signal(false);
  protected readonly saveError = signal<string | null>(null);

  protected readonly form = new FormGroup({
    reason: new FormControl<ComplaintReason | null>(null, { validators: [Validators.required] }),
    explanation: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(COMPLAINT_EXPLANATION_MAX_LENGTH)],
    }),
    imageReported: new FormControl(false, { nonNullable: true }),
  });
  protected readonly explanationLength = toSignal(
    this.form.controls.explanation.valueChanges.pipe(map((v) => v.length)),
    { initialValue: 0 },
  );

  constructor() {
    afterNextRender(() => this.dialog().nativeElement.showModal());
  }

  protected reasonError(): string | null {
    const control = this.form.controls.reason;
    return control.touched && control.invalid ? 'Choose the reason for the report.' : null;
  }

  // Esc must not close the form while the report is being sent
  protected onCancel(event: Event): void {
    if (this.saving()) event.preventDefault();
  }

  protected submit(): void {
    if (this.saving()) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const { reason, explanation, imageReported } = this.form.getRawValue();
    this.saving.set(true);
    this.saveError.set(null);

    this.api
      .submit({
        type: this.type(),
        targetId: this.targetId(),
        reason: reason!,
        explanation: explanation.trim() || null,
        imageReported,
      })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: () => {
          this.toasts.success('Your report was sent to the administrators.');
          this.dialog().nativeElement.close();
        },
        error: (err) => this.saveError.set(apiErrorMessage(err, 'Could not send the report.')),
      });
  }
}
