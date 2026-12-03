import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';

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

  protected readonly avatarUrl = computed(() => fileUrl(this.profiles.currentProfile()?.profilePictureUrl));

  constructor() {
    if (this.auth.isLoggedIn()) this.profiles.loadCurrent();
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
    this.router.navigate(['/home']);
  }
}
