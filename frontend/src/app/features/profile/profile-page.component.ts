import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { NotificationService } from '../../core/services/notification.service';
import { catchError, of, switchMap, tap } from 'rxjs';
import { apiErrorMessage, fileUrl } from '../../core/api';
import { Profile, regionLabel } from '../../core/models/profile.model';
import { AuthService } from '../../core/services/auth.service';
import { ToastContainerComponent } from '../../shared/components/toast-container/toast-container.component';
import { ProfileService } from './profile.service';

// /profile -> own profile, /profile/:username -> that user's profile
@Component({
  selector: 'app-profile-page',
  imports: [RouterLink, ToastContainerComponent],
  templateUrl: './profile-page.component.html',
})
export class ProfilePageComponent {
  // route param; undefined on /profile
  readonly username = input<string>();

  private readonly api = inject(ProfileService);
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);
private readonly router = inject(Router);

  protected readonly profile = signal<Profile | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly notFound = signal(false);
  private readonly reloadTick = signal(0);

  // also true when a signed-in user opens /profile/<their own username>
  protected readonly isOwn = computed(() => {
    const p = this.profile();
    return !!p && (p.own || p.username === this.auth.getUsername());
  });
  protected readonly pictureUrl = computed(() => fileUrl(this.profile()?.profilePictureUrl));
  protected readonly region = computed(() => regionLabel(this.profile()?.region ?? null));
  protected readonly initial = computed(() => this.profile()?.username.charAt(0).toUpperCase() ?? '?');

  constructor() {
    const request = computed(() => ({ username: this.username(), tick: this.reloadTick() }));

    toObservable(request)
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.error.set(null);
          this.notFound.set(false);
        }),
        switchMap(({ username }) =>
          (username ? this.api.getByUsername(username) : this.api.getMe()).pipe(
            catchError((err: unknown) => {
              if (err instanceof HttpErrorResponse && err.status === 404) {
                this.notFound.set(true);
              } else {
                this.error.set(apiErrorMessage(err, 'Could not load the profile.'));
              }
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((profile) => {
        this.profile.set(profile);
        this.loading.set(false);
      });
  }

  protected reload(): void {
    this.reloadTick.update((n) => n + 1);
  }

  protected signOut(): void {
  this.auth.logout();
  this.api.clearCurrent();
  this.notifications.clear();
  this.router.navigate(['/auth/login']);
}
}
