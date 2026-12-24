import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LOOKUP_TYPES } from '../../core/models/lookup.model';

@Component({
  selector: 'app-admin-page',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <section class="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8">
      <header>
        <h1 class="text-2xl font-bold text-primary">Admin</h1>
        <p class="text-base-content/70">Manage the values used in recipes, category requests, administrators and content reports.</p>
      </header>

      <nav role="tablist" class="tabs tabs-border overflow-x-auto" aria-label="Admin sections">
        @for (t of types; track t.type) {
          <a role="tab" class="tab whitespace-nowrap" [routerLink]="t.type" routerLinkActive="tab-active">
            {{ t.title }}
          </a>
        }
        <a role="tab" class="tab whitespace-nowrap" routerLink="category-requests" routerLinkActive="tab-active">
          Category requests
        </a>
        <a role="tab" class="tab whitespace-nowrap" routerLink="users" routerLinkActive="tab-active">Users</a>
        <a role="tab" class="tab whitespace-nowrap" routerLink="reports" routerLinkActive="tab-active">Reports</a>
      </nav>

      <router-outlet />
    </section>
  `,
})
export class AdminPageComponent {
  protected readonly types = LOOKUP_TYPES;
}
