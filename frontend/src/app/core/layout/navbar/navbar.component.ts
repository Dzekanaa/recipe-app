import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';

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
            <a routerLink="/profile" routerLinkActive="btn-active" [routerLinkActiveOptions]="{ exact: true }"
              class="btn btn-ghost btn-sm">
              {{ auth.getUsername() }}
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

  protected readonly links = [
    { label: 'Home', path: '/home' },
    { label: 'Favorite Recipes', path: '/recipes' },
    { label: 'Pantry', path: '/pantry' },
    { label: 'Shopping lists', path: '/shopping-lists' },
    { label: 'Help', path: '/help' },
  ];

  protected signOut(): void {
    this.auth.logout();
    this.router.navigate(['/home']);
  }
}
