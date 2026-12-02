import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, debounceTime, distinctUntilChanged, finalize, map, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import { Page } from '../../../core/models/page.model';
import { AdminUser } from '../../../core/models/user.model';
import { AuthService } from '../../../core/services/auth.service';
import { AdminUserService } from '../admin-user.service';

// Simple page for giving users the administrator role.
@Component({
  selector: 'app-admin-users',
  templateUrl: './admin-users.component.html',
  host: { '(document:keydown.escape)': 'closeDialog()' },
})
export class AdminUsersComponent {
  private readonly api = inject(AdminUserService);
  protected readonly currentUsername = inject(AuthService).getUsername();

  private readonly pageSize = 10;
  protected readonly searchText = signal('');
  protected readonly page = signal(0);
  private readonly reloadTick = signal(0);

  private readonly search = toSignal(
    toObservable(this.searchText).pipe(
      debounceTime(300),
      map((s) => s.trim()),
      distinctUntilChanged(),
      tap(() => this.page.set(0)),
    ),
    { initialValue: '' },
  );

  private readonly query = computed(() => ({
    tick: this.reloadTick(),
    params: { search: this.search(), page: this.page(), size: this.pageSize },
  }));

  protected readonly result = signal<Page<AdminUser> | null>(null);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);

  protected readonly confirmUser = signal<AdminUser | null>(null);
  protected readonly saving = signal(false);
  protected readonly dialogError = signal<string | null>(null);
  protected readonly notice = signal<{ type: 'success' | 'error'; text: string } | null>(null);
  private noticeTimer?: ReturnType<typeof setTimeout>;

  protected readonly rangeStart = computed(() => {
    const r = this.result();
    return r && r.content.length ? r.page * r.size + 1 : 0;
  });
  protected readonly rangeEnd = computed(() => {
    const r = this.result();
    return r ? r.page * r.size + r.content.length : 0;
  });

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
              this.loadError.set(apiErrorMessage(err, 'Could not load users.'));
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

  protected goTo(page: number): void {
    this.page.set(page);
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }

  protected openConfirm(user: AdminUser): void {
    this.dialogError.set(null);
    this.confirmUser.set(user);
  }

  protected closeDialog(): void {
    if (!this.saving()) this.confirmUser.set(null);
  }

  protected confirmAssign(): void {
    const user = this.confirmUser();
    if (!user) return;
    this.saving.set(true);
    this.api
      .assignAdminRole(user.id)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (saved) => {
          this.confirmUser.set(null);
          this.showNotice(
            'success',
            `${saved.username} is now an administrator. The change applies after their next sign-in.`,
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
