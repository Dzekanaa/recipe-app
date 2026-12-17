import { Component, computed, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { NotificationService } from '../../services/notification.service';

import { fileUrl } from '../../api';
import { ProfileService } from '../../../features/profile/profile.service';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="">
      <nav class="navbar border-bottom border-base-300 bg-base-100 px-12 shadow-sm" style="border-bottom-width: 1.5px;">
        <div class="navbar-start gap-8">
          <a routerLink="/home" aria-label="Slop & Fries home">
            <img src="logo.svg" alt="Slop & Fries logo" class="h-10 w-10" />
          </a>

          <ul class="hidden gap-6 md:flex">
            @for (link of links; track link.path) {
              <li>
                <a
                  [routerLink]="link.path"
                  routerLinkActive="opacity-100"
                  class="font-bold text-basecontent opacity-50 hover:opacity-100"
                >
                  {{ link.label }}
                </a>
              </li>
            }
            @if (auth.isAdmin()) {
              <li>
                <a
                  routerLink="/admin"
                  routerLinkActive="opacity-100"
                  class="font-bold text-basecontent opacity-50 hover:opacity-100"
                >
                  Admin
                </a>
              </li>
            }
          </ul>
        </div>

        <div class="navbar-end gap-3">
          @if (auth.isLoggedIn()) {
            <a routerLink="/recipes/mine" routerLinkActive="text-primary" class="btn btn-ghost btn-sm">My recipes</a>
            <a routerLink="/recipes/new" class="btn btn-primary btn-sm" title="Share a new recipe">
              <span aria-hidden="true">+</span> New recipe
            </a>
            <a
              routerLink="/notifications"
              routerLinkActive="text-primary"
              class="btn btn-ghost btn-circle btn-sm indicator"
              [attr.aria-label]="notificationsLabel()"
              [title]="notificationsLabel()"
            >
              @if (unread() > 0) {
                <span class="indicator-item badge badge-primary badge-xs">{{ unread() > 99 ? '99+' : unread() }}</span>
              }
              <svg class="h-5 w-5" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none"
                stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" />
                <path d="M10.3 21a1.94 1.94 0 0 0 3.4 0" />
              </svg>
            </a>
            <a
              routerLink="/profile"
              routerLinkActive
              #profileLink="routerLinkActive"
              [routerLinkActiveOptions]="{ exact: true }"
              class="block h-9 w-9 shrink-0 overflow-hidden rounded-full ring-2 transition hover:ring-primary"
              [class.ring-primary]="profileLink.isActive"
              [class.ring-base-300]="!profileLink.isActive"
              [title]="auth.getUsername()"
              [attr.aria-label]="'Your profile (' + auth.getUsername() + ')'"
            >
              @if (avatarUrl(); as src) {
                <img [src]="src" alt="" class="h-full w-full object-cover" />
              } @else {
                <span class="flex h-full w-full items-center justify-center bg-primary text-sm font-bold text-primary-content">
                  {{ initial() }}
                </span>
              }
            </a>
            <button type="button" class="btn btn-outline btn-primary btn-sm" (click)="signOut()">Sign out</button>
          } @else {
            <a routerLink="/auth/login" class="btn btn-outline btn-primary btn-sm">Sign in</a>
            <a routerLink="/auth/register" class="btn btn-primary btn-sm">Register</a>
          }
        </div>
      </nav>
    </header>
  `,
})
export class NavbarComponent {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly profiles = inject(ProfileService);
  private readonly notifications = inject(NotificationService);

  protected readonly avatarUrl = computed(() => fileUrl(this.profiles.currentProfile()?.profilePictureUrl));
  protected readonly unread = this.notifications.unreadCount;
  protected readonly notificationsLabel = computed(() =>
    this.unread() > 0 ? `Notifications (${this.unread()} unread)` : 'Notifications',
  );

  constructor() {
    if (this.auth.isLoggedIn()) {
      this.profiles.loadCurrent();
      this.notifications.refreshUnread();
    }
    // keep the badge fresh: check again after every page change
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => {
        if (this.auth.isLoggedIn()) this.notifications.refreshUnread();
      });
  }

  protected initial(): string {
    return this.auth.getUsername()?.charAt(0).toUpperCase() ?? '?';
  }

  protected readonly links = [
    { label: 'Home', path: '/home' },
    { label: 'Favorite Recipes', path: '/recipes' },
    { label: 'Pantry', path: '/pantry' },
    { label: 'Shopping lists', path: '/shopping-lists' },
    { label: 'Help', path: '/help' },
  ];

  protected signOut(): void {
    this.auth.logout();
    this.profiles.clearCurrent();
    this.notifications.clear();
    this.router.navigate(['/auth/login']);
  }
}
