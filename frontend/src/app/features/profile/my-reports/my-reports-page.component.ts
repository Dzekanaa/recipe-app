import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, finalize, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  Complaint,
  COMPLAINT_STATUS_LABELS,
  complaintReasonLabel,
  ComplaintStatus,
} from '../../../core/models/complaint.model';
import { Page } from '../../../core/models/page.model';
import { ComplaintService } from '../../../core/services/complaint.service';
import { ToastService } from '../../../core/services/toast.service';
import { ToastContainerComponent } from '../../../shared/components/toast-container/toast-container.component';

// /profile/reports: own reports with their status
@Component({
  selector: 'app-my-reports-page',
  imports: [DatePipe, RouterLink, ToastContainerComponent],
  templateUrl: './my-reports-page.component.html',
})
export class MyReportsPageComponent {
  private readonly api = inject(ComplaintService);
  private readonly toasts = inject(ToastService);

  protected readonly statusLabels = COMPLAINT_STATUS_LABELS;
  protected readonly reasonLabel = complaintReasonLabel;
  protected readonly badgeClass: Record<ComplaintStatus, string> = {
    NEW: 'badge-info',
    ACCEPTED: 'badge-success',
    REJECTED: 'badge-error',
    WITHDRAWN: 'badge-neutral',
  };

  private readonly pageSize = 10;
  protected readonly page = signal(0);
  private readonly reloadTick = signal(0);
  private readonly query = computed(() => ({ page: this.page(), tick: this.reloadTick() }));

  protected readonly result = signal<Page<Complaint> | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly withdrawingId = signal<number | null>(null);

  constructor() {
    toObservable(this.query)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.error.set(null);
        }),
        switchMap(({ page }) =>
          this.api.listMine(page, this.pageSize).pipe(
            catchError((err) => {
              this.error.set(apiErrorMessage(err, 'Could not load your reports.'));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((res) => {
        this.loading.set(false);
        if (res) this.result.set(res);
      });
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }

  protected withdraw(c: Complaint): void {
    if (!confirm(`Withdraw your report of "${c.targetTitle}"?`)) return;
    this.withdrawingId.set(c.id);
    this.api
      .withdraw(c.id)
      .pipe(finalize(() => this.withdrawingId.set(null)))
      .subscribe({
        next: (saved) => {
          this.replace(saved);
          this.toasts.success('Your report was withdrawn.');
        },
        error: (err) => {
          this.toasts.error(apiErrorMessage(err, 'Could not withdraw the report.'));
          this.reload(); // an administrator may have decided in the meantime
        },
      });
  }

  private replace(saved: Complaint): void {
    this.result.update((r) =>
      r ? { ...r, content: r.content.map((x) => (x.id === saved.id ? saved : x)) } : r,
    );
  }
}
