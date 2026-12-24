import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { catchError, finalize, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../core/api';
import { AppNotification } from '../../core/models/notification.model';
import { Page } from '../../core/models/page.model';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-notifications-page',
  imports: [DatePipe],
  template: `
    <section class="mx-auto flex max-w-3xl flex-col gap-4 px-4 py-8">
      <header class="flex flex-wrap items-center justify-between gap-3">
        <h1 class="text-2xl font-bold">Notifications</h1>
        @if (notifications.unreadCount() > 0) {
          <button type="button" class="btn btn-ghost btn-sm" [disabled]="busy()" (click)="markAllRead()">
            Mark all as read
          </button>
        }
      </header>

      @if (error(); as e) {
        <div role="alert" class="alert alert-error alert-soft">
          <span>{{ e }}</span>
          <button type="button" class="btn btn-sm" (click)="reload()">Try again</button>
        </div>
      }

      <div class="relative min-h-24">
        <ul class="flex flex-col gap-2">
          @for (n of result()?.content ?? []; track n.id) {
            <li
              class="flex items-start gap-3 rounded-box border p-4"
              [class]="n.read ? 'border-base-300 bg-base-100' : 'border-primary/30 bg-primary/5'"
            >
              <span
                class="mt-2 h-2 w-2 shrink-0 rounded-full"
                [class.bg-primary]="!n.read"
                [attr.aria-label]="n.read ? null : 'Unread'"
              ></span>

              <div class="flex min-w-0 flex-1 flex-col gap-1">
                <p [class.font-semibold]="!n.read">{{ n.message }}</p>
                <div class="flex flex-wrap items-center gap-3 text-xs text-base-content/60">
                  <span>{{ n.createdAt | date: 'd MMM y, HH:mm' }}</span>
                  @if (linkFor(n)) {
                    <button type="button" class="link link-primary" (click)="open(n)">Open</button>
                  }
                </div>
              </div>

              <button type="button" class="btn btn-ghost btn-xs shrink-0" (click)="toggleRead(n)">
                {{ n.read ? 'Mark as unread' : 'Mark as read' }}
              </button>
            </li>
          } @empty {
            @if (!loading() && !error()) {
              <li class="rounded-box border border-base-300 bg-base-100 py-10 text-center text-base-content/60">
                You have no notifications.
              </li>
            }
          }
        </ul>

        @if (loading()) {
          <div class="absolute inset-0 flex items-center justify-center bg-base-100/60">
            <span class="loading loading-spinner loading-md" aria-label="Loading"></span>
          </div>
        }
      </div>

      @if (result(); as r) {
        @if (r.totalPages > 1) {
          <div class="join self-center">
            <button type="button" class="join-item btn btn-sm" aria-label="Previous page"
              [disabled]="r.page === 0" (click)="page.set(r.page - 1)">«</button>
            <span class="join-item btn btn-sm pointer-events-none">Page {{ r.page + 1 }} of {{ r.totalPages }}</span>
            <button type="button" class="join-item btn btn-sm" aria-label="Next page"
              [disabled]="r.page >= r.totalPages - 1" (click)="page.set(r.page + 1)">»</button>
          </div>
        }
      }
    </section>
  `,
})
export class NotificationsPageComponent {
  protected readonly notifications = inject(NotificationService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly pageSize = 20;
  protected readonly page = signal(0);
  private readonly reloadTick = signal(0);
  private readonly query = computed(() => ({ page: this.page(), tick: this.reloadTick() }));

  protected readonly result = signal<Page<AppNotification> | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  constructor() {
    this.notifications.refreshUnread();

    toObservable(this.query)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.error.set(null);
        }),
        switchMap(({ page }) =>
          this.notifications.list(page, this.pageSize).pipe(
            catchError((err) => {
              this.error.set(apiErrorMessage(err, 'Could not load your notifications.'));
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

  // where "Open" leads, null = nothing to open
  protected linkFor(n: AppNotification): string | null {
    switch (n.type) {
      case 'CATEGORY_REQUEST_SUBMITTED':
        return this.auth.isAdmin() ? '/admin/category-requests' : null;
      case 'COMPLAINT_SUBMITTED':
        return this.auth.isAdmin() && n.targetId ? `/admin/reports/${n.targetId}` : null;
      case 'COMPLAINT_DECISION':
        return '/profile/reports';
      default:
        return null;
    }
  }

  protected open(n: AppNotification): void {
    const link = this.linkFor(n);
    if (!n.read) this.notifications.setRead(n.id, true).subscribe({ error: () => {} });
    if (link) this.router.navigateByUrl(link);
  }

  protected toggleRead(n: AppNotification): void {
    this.notifications.setRead(n.id, !n.read).subscribe({
      next: (saved) => this.replace(saved),
      error: (err) => this.error.set(apiErrorMessage(err)),
    });
  }

  protected markAllRead(): void {
    this.busy.set(true);
    this.notifications
      .markAllRead()
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: () => this.reload(),
        error: (err) => this.error.set(apiErrorMessage(err)),
      });
  }

  private replace(saved: AppNotification): void {
    this.result.update((r) =>
      r ? { ...r, content: r.content.map((x) => (x.id === saved.id ? saved : x)) } : r,
    );
  }
}
