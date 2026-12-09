import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { apiErrorMessage } from '../../core/api';
import { RegistrationService } from '../../core/services/registration.service';
import { AuthShellComponent } from './auth-shell.component';

type ActivationState = 'loading' | 'success' | 'error';

// Opened from the link in the activation e-mail: /auth/activate?token=...
@Component({
  selector: 'app-activate-page',
  imports: [RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell wave="register">
      <div class="flex w-full max-w-sm flex-col text-center md:max-w-72">
        @switch (state()) {
          @case ('loading') {
            <h1 class="text-2xl font-bold text-black">Activating your account</h1>
            <span class="loading loading-spinner mx-auto mt-6 text-primary" role="status"></span>
          }
          @case ('success') {
            <h1 class="text-2xl font-bold text-black">Account activated</h1>
            <p class="mt-2 text-sm text-black" role="status">Your account is now active.</p>
            <a routerLink="/auth/login" class="btn btn-primary mt-6 w-full rounded-lg">Sign in</a>
          }
          @case ('error') {
            <h1 class="text-2xl font-bold text-black">Activation failed</h1>
            <div class="alert alert-error mt-4 py-2 text-sm" role="alert">
              <span>{{ error() }}</span>
            </div>
            <a routerLink="/auth/register" class="btn btn-primary mt-6 w-full rounded-lg">
              Register again
            </a>
            <p class="mt-5 text-xs text-base-content/70">
              Already activated?
              <a routerLink="/auth/login" class="font-medium text-base-content hover:underline">
                Sign in.
              </a>
            </p>
          }
        }
      </div>
    </app-auth-shell>
  `,
})
export class ActivatePageComponent implements OnInit {
  private readonly registration = inject(RegistrationService);

  // the "token" query parameter (bound to the input by withComponentInputBinding)
  readonly token = input<string>();

  protected readonly state = signal<ActivationState>('loading');
  protected readonly error = signal('');

  ngOnInit(): void {
    const token = this.token();
    if (!token) {
      this.fail('This activation link is invalid or has expired.');
      return;
    }

    this.registration.activate(token).subscribe({
      next: () => this.state.set('success'),
      error: (err: unknown) =>
        this.fail(apiErrorMessage(err, 'Activation failed. Please try again.')),
    });
  }

  private fail(message: string): void {
    this.error.set(message);
    this.state.set('error');
  }
}
