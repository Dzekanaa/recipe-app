import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  Complaint,
  COMPLAINT_STATUS_LABELS,
  complaintReasonLabel,
  ComplaintStatus,
} from '../../../core/models/complaint.model';
import { Page } from '../../../core/models/page.model';
import { AdminComplaintService, ComplaintSort, ComplaintView } from '../admin-complaint.service';

// /admin/reports: active and processed reports
@Component({
  selector: 'app-admin-reports',
  imports: [DatePipe, RouterLink],
  templateUrl: './admin-reports.component.html',
})
export class AdminReportsComponent {
  private readonly api = inject(AdminComplaintService);

  protected readonly statusLabels = COMPLAINT_STATUS_LABELS;
  protected readonly reasonLabel = complaintReasonLabel;
  protected readonly badgeClass: Record<ComplaintStatus, string> = {
    NEW: 'badge-info',
    ACCEPTED: 'badge-success',
    REJECTED: 'badge-error',
    WITHDRAWN: 'badge-neutral',
  };
  protected readonly views: { value: ComplaintView; label: string }[] = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'PROCESSED', label: 'Processed' },
  ];

  protected readonly columns: { key: ComplaintSort; label: string }[] = [
    { key: 'date', label: 'Date' },
    { key: 'recipe', label: 'Recipe' },
    { key: 'reporter', label: 'Reported by' },
    { key: 'reason', label: 'Reason' },
    { key: 'status', label: 'Status' },
  ];

  private readonly pageSize = 10;
  protected readonly search = signal('');
  protected readonly sort = signal<ComplaintSort>('date');
  protected readonly direction = signal<'asc' | 'desc'>('desc');
  private searchTimer?: ReturnType<typeof setTimeout>;
  protected readonly view = signal<ComplaintView>('ACTIVE');
  protected readonly page = signal(0);
  private readonly reloadTick = signal(0);
  private readonly query = computed(() => ({
    tick: this.reloadTick(),
    params: {
      view: this.view(),
      search: this.search(),
      sort: this.sort(),
      direction: this.direction(),
      page: this.page(),
      size: this.pageSize,
    },
  }));

  protected readonly result = signal<Page<Complaint> | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    toObservable(this.query)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
        }),
        switchMap(({ params }) =>
          this.api.list(params).pipe(
            catchError((err) => {
              this.loadError.set(apiErrorMessage(err, 'Could not load the reports.'));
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

  protected setView(view: ComplaintView): void {
    this.view.set(view);
    this.page.set(0);
  }

  // waits until the admin stops typing
  protected onSearch(value: string): void {
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value.trim());
      this.page.set(0);
    }, 300);
  }

  // a second click on the same column reverses the order
  protected sortBy(key: ComplaintSort): void {
    if (this.sort() === key) {
      this.direction.update((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      this.sort.set(key);
      this.direction.set('asc');
    }
    this.page.set(0);
  }

  protected goTo(page: number): void {
    this.page.set(page);
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }
}
