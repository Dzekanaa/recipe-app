import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, debounceTime, distinctUntilChanged, finalize, map, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage } from '../../../core/api';
import { AdminLookupItem, LookupType, lookupConfig } from '../../../core/models/lookup.model';
import { Page } from '../../../core/models/page.model';
import { notBlank } from '../../../shared/validators/not-blank.validator';
import { AdminLookupService, LookupQuery } from '../admin-lookup.service';

type SortField = LookupQuery['sort'];

type Dialog =
  | { kind: 'form'; item: AdminLookupItem | null } // item null = add
  | { kind: 'confirm-edit'; item: AdminLookupItem; newName: string }
  | { kind: 'confirm-delete'; item: AdminLookupItem };

// One table component for all five lookup types; :type from the URL decides which one.
@Component({
  selector: 'app-lookup-table',
  imports: [ReactiveFormsModule],
  templateUrl: './lookup-table.component.html',
  host: { '(document:keydown.escape)': 'closeDialog()' },
})
export class LookupTableComponent {
  // bound from the route param /admin/:type
  readonly type = input.required<LookupType>();

  private readonly api = inject(AdminLookupService);

  protected readonly config = computed(() => lookupConfig(this.type()));
  protected readonly pageSizes = [5, 10, 20, 50];

  // ---------------------------------------------------------------- query state
  protected readonly searchText = signal('');
  protected readonly page = signal(0);
  protected readonly size = signal(10);
  protected readonly sort = signal<SortField>('name');
  protected readonly dir = signal<'asc' | 'desc'>('asc');
  private readonly reloadTick = signal(0);

  // wait until the user stops typing, then go back to the first page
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
    type: this.type(),
    tick: this.reloadTick(),
    params: {
      search: this.search(),
      page: this.page(),
      size: this.size(),
      sort: this.sort(),
      dir: this.dir(),
    } satisfies LookupQuery,
  }));

  // -------------------------------------------------------------------- results
  protected readonly result = signal<Page<AdminLookupItem> | null>(null);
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
  // at most 5 page buttons around the current page
  protected readonly pageNumbers = computed(() => {
    const r = this.result();
    if (!r || r.totalPages <= 1) return [];
    const start = Math.max(0, Math.min(r.page - 2, r.totalPages - 5));
    const end = Math.min(r.totalPages, start + 5);
    return Array.from({ length: end - start }, (_, i) => start + i);
  });

  // -------------------------------------------------------------------- dialogs
  protected readonly dialog = signal<Dialog | null>(null);
  protected readonly formDialog = computed(() => narrow(this.dialog(), 'form'));
  protected readonly editConfirm = computed(() => narrow(this.dialog(), 'confirm-edit'));
  protected readonly deleteConfirm = computed(() => narrow(this.dialog(), 'confirm-delete'));
  protected readonly saving = signal(false);
  protected readonly dialogError = signal<string | null>(null);

  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [notBlank, Validators.maxLength(100)],
    }),
  });

  protected readonly notice = signal<{ type: 'success' | 'error'; text: string } | null>(null);
  private noticeTimer?: ReturnType<typeof setTimeout>;

  constructor() {
    // switching tabs reuses this component, so start each type from a clean state
    effect(() => {
      this.type();
      untracked(() => {
        this.searchText.set('');
        this.page.set(0);
        this.sort.set('name');
        this.dir.set('asc');
        this.result.set(null);
        this.dialog.set(null);
      });
    });

    toObservable(this.query)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
        }),
        // switchMap cancels the previous request, so an older response never overwrites a newer one
        switchMap(({ type, params }) =>
          this.api.list(type, params).pipe(
            catchError((err) => {
              this.loadError.set(apiErrorMessage(err, 'Could not load the data.'));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((res) => {
        this.loading.set(false);
        if (!res) return;
        // e.g. the last row of the last page was deleted: step back to the new last page
        if (res.content.length === 0 && res.page > 0 && res.totalPages > 0) {
          this.page.set(res.totalPages - 1);
          return;
        }
        this.result.set(res);
      });
  }

  // ---------------------------------------------------------------- table actions

  protected toggleSort(field: SortField): void {
    if (this.sort() === field) {
      this.dir.update((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      this.sort.set(field);
      this.dir.set('asc');
    }
    this.page.set(0);
  }

  protected ariaSort(field: SortField): 'ascending' | 'descending' | 'none' {
    if (this.sort() !== field) return 'none';
    return this.dir() === 'asc' ? 'ascending' : 'descending';
  }

  protected sortIcon(field: SortField): string {
    if (this.sort() !== field) return '↕';
    return this.dir() === 'asc' ? '↑' : '↓';
  }

  protected setSize(size: number): void {
    this.size.set(size);
    this.page.set(0);
  }

  protected goTo(page: number): void {
    this.page.set(page);
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }

  // ------------------------------------------------------------- add / edit

  protected openCreate(): void {
    this.openForm(null, '');
  }

  protected openEdit(item: AdminLookupItem): void {
    this.openForm(item, item.name);
  }

  protected nameError(): string | null {
    const control = this.form.controls.name;
    if (!control.touched || control.valid) return null;
    if (control.hasError('required')) return 'Name is required.';
    if (control.hasError('maxlength')) return 'Name can have at most 100 characters.';
    return null;
  }

  protected submitForm(): void {
    const d = this.formDialog();
    if (!d || this.saving()) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const name = this.form.controls.name.value.trim().replace(/\s+/g, ' ');
    if (!d.item) {
      this.create(name);
    } else if (name === d.item.name) {
      this.closeDialog(); // nothing changed
    } else {
      this.dialogError.set(null);
      this.dialog.set({ kind: 'confirm-edit', item: d.item, newName: name });
    }
  }

  protected backToForm(): void {
    const d = this.editConfirm();
    if (d) this.openForm(d.item, d.newName);
  }

  protected confirmEdit(): void {
    const d = this.editConfirm();
    if (!d) return;
    this.saving.set(true);
    this.api
      .update(this.type(), d.item.id, d.newName)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (saved) => {
          this.dialog.set(null);
          this.showNotice('success', `Renamed "${d.item.name}" to "${saved.name}".`);
          this.reload();
        },
        error: (err) => {
          if (isStatus(err, 404)) {
            this.dialog.set(null);
            this.showNotice('error', apiErrorMessage(err));
            this.reload();
            return;
          }
          // e.g. the name already exists: go back to the form and show why
          this.openForm(d.item, d.newName);
          this.dialogError.set(apiErrorMessage(err));
        },
      });
  }

  private create(name: string): void {
    this.saving.set(true);
    this.dialogError.set(null);
    this.api
      .create(this.type(), name)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (saved) => {
          this.dialog.set(null);
          this.showNotice('success', `Added "${saved.name}".`);
          this.reload();
        },
        error: (err) => this.dialogError.set(apiErrorMessage(err)),
      });
  }

  private openForm(item: AdminLookupItem | null, name: string): void {
    this.form.reset({ name });
    this.dialogError.set(null);
    this.dialog.set({ kind: 'form', item });
  }

  // ------------------------------------------------------------------ delete

  protected openDelete(item: AdminLookupItem): void {
    this.dialogError.set(null);
    this.dialog.set({ kind: 'confirm-delete', item });
  }

  protected confirmDelete(): void {
    const d = this.deleteConfirm();
    if (!d) return;
    this.saving.set(true);
    this.api
      .delete(this.type(), d.item.id)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: () => {
          this.dialog.set(null);
          this.showNotice('success', `Deleted "${d.item.name}".`);
          this.reload();
        },
        error: (err) => {
          // 409 = became used in the meantime; the message from the server explains where
          this.dialogError.set(apiErrorMessage(err));
          this.reload();
        },
      });
  }

  // ------------------------------------------------------------------ common

  protected closeDialog(): void {
    if (this.saving()) return;
    this.dialog.set(null);
  }

  private showNotice(type: 'success' | 'error', text: string): void {
    clearTimeout(this.noticeTimer);
    this.notice.set({ type, text });
    this.noticeTimer = setTimeout(() => this.notice.set(null), 4000);
  }
}

function narrow<K extends Dialog['kind']>(
  d: Dialog | null,
  kind: K,
): Extract<Dialog, { kind: K }> | null {
  return d?.kind === kind ? (d as Extract<Dialog, { kind: K }>) : null;
}

function isStatus(err: unknown, status: number): boolean {
  return err instanceof HttpErrorResponse && err.status === status;
}
