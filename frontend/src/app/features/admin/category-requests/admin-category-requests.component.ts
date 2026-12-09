import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { catchError, finalize, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import {
  CATEGORY_REQUEST_STATUS_LABELS,
  CategoryRequest,
  CategoryRequestStatus,
} from '../../../core/models/category-request.model';
import { Page } from '../../../core/models/page.model';
import { LookupService } from '../../../core/services/lookup.service';
import { AdminCategoryRequestService, CategoryRequestFilter } from '../admin-category-request.service';

type Dialog = { kind: 'accept'; item: CategoryRequest } | { kind: 'reject'; item: CategoryRequest };

// /admin/category-requests: accept or reject users' requests for new ingredient categories
@Component({
  selector: 'app-admin-category-requests',
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './admin-category-requests.component.html',
  host: { '(document:keydown.escape)': 'closeDialog()' },
})
export class AdminCategoryRequestsComponent {
  private readonly api = inject(AdminCategoryRequestService);
  protected readonly lookups = inject(LookupService);

  protected readonly statusLabels = CATEGORY_REQUEST_STATUS_LABELS;
  protected readonly filters: { value: CategoryRequestFilter; label: string }[] = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'ACCEPTED', label: 'Accepted' },
    { value: 'REJECTED', label: 'Rejected' },
    { value: 'ALTERNATIVE_PROPOSED', label: 'Other category chosen' },
    { value: '', label: 'All' },
  ];

  private readonly pageSize = 10;
  protected readonly status = signal<CategoryRequestFilter>('PENDING');
  protected readonly page = signal(0);
  private readonly reloadTick = signal(0);

  private readonly query = computed(() => ({
    tick: this.reloadTick(),
    params: { status: this.status(), page: this.page(), size: this.pageSize },
  }));

  protected readonly result = signal<Page<CategoryRequest> | null>(null);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);

  protected readonly rangeStart = computed(() => {
    const r = this.result();
    return r && r.content.length ? r.page * r.size + 1 : 0;
  });
  protected readonly rangeEnd = computed(() => {
    const r = this.result();
    return r ? r.page * r.size + r.content.length : 0;
  });

  // ---------------------------------------------------------------- dialogs
  protected readonly dialog = signal<Dialog | null>(null);
  protected readonly acceptDialog = computed(() => {
    const d = this.dialog();
    return d?.kind === 'accept' ? d : null;
  });
  protected readonly rejectDialog = computed(() => {
    const d = this.dialog();
    return d?.kind === 'reject' ? d : null;
  });
  protected readonly saving = signal(false);
  protected readonly dialogError = signal<string | null>(null);
  // existing category to put the ingredient in when rejecting; null = plain rejection
  protected readonly alternative = new FormControl<number | null>(null);

  protected readonly notice = signal<{ type: 'success' | 'error'; text: string } | null>(null);
  private noticeTimer?: ReturnType<typeof setTimeout>;

  constructor() {
    this.lookups.load(); // ingredient categories for the "reject" dialog

    toObservable(this.query)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
        }),
        switchMap(({ params }) =>
          this.api.list(params).pipe(
            catchError((err) => {
              this.loadError.set(apiErrorMessage(err, 'Could not load the requests.'));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((res) => {
        this.loading.set(false);
        if (!res) return;
        // the last request on the last page was decided: step back to the new last page
        if (res.content.length === 0 && res.page > 0 && res.totalPages > 0) {
          this.page.set(res.totalPages - 1);
          return;
        }
        this.result.set(res);
      });
  }

  // ------------------------------------------------------------------ table

  protected setStatus(status: CategoryRequestFilter): void {
    this.status.set(status);
    this.page.set(0);
  }

  protected goTo(page: number): void {
    this.page.set(page);
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }

  protected badgeClass(status: CategoryRequestStatus): string {
    switch (status) {
      case 'PENDING':
        return 'badge-warning';
      case 'ACCEPTED':
        return 'badge-success';
      case 'REJECTED':
        return 'badge-error';
      case 'ALTERNATIVE_PROPOSED':
        return 'badge-info';
    }
  }

  // ---------------------------------------------------------------- actions

  protected openAccept(item: CategoryRequest): void {
    this.dialogError.set(null);
    this.dialog.set({ kind: 'accept', item });
  }

  protected openReject(item: CategoryRequest): void {
    this.dialogError.set(null);
    this.alternative.reset(null);
    this.dialog.set({ kind: 'reject', item });
  }

  protected closeDialog(): void {
    if (!this.saving()) this.dialog.set(null);
  }

  protected confirmAccept(): void {
    const d = this.acceptDialog();
    if (!d || this.saving()) return;
    this.saving.set(true);
    this.dialogError.set(null);
    this.api
      .accept(d.item.id)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (saved) => {
          this.dialog.set(null);
          this.showNotice('success', `Accepted. "${saved.ingredientName}" is now in "${saved.currentCategoryName}".`);
          this.reload();
        },
        error: (err) => {
          // e.g. 409: another admin decided in the meantime
          this.dialogError.set(apiErrorMessage(err));
          this.reload();
        },
      });
  }

  protected confirmReject(): void {
    const d = this.rejectDialog();
    if (!d || this.saving()) return;
    this.saving.set(true);
    this.dialogError.set(null);
    this.api
      .reject(d.item.id, this.alternative.value)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (saved) => {
          this.dialog.set(null);
          this.showNotice(
            'success',
            saved.proposedCategoryName
              ? `Rejected. "${saved.ingredientName}" was moved to "${saved.proposedCategoryName}".`
              : 'Request rejected.',
          );
          this.reload();
        },
        error: (err) => {
          this.dialogError.set(apiErrorMessage(err));
          this.reload();
        },
      });
  }

  private showNotice(type: 'success' | 'error', text: string): void {
    clearTimeout(this.noticeTimer);
    this.notice.set({ type, text });
    this.noticeTimer = setTimeout(() => this.notice.set(null), 5000);
  }
}
