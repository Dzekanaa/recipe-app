import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { apiErrorMessage } from '../../core/api';
import { RegistrationService } from '../../core/services/registration.service';
import { emailFormat } from '../../shared/validators/email-format.validator';
import { notBlank } from '../../shared/validators/not-blank.validator';
import {
  PASSWORD_RULES_MESSAGE,
  passwordCriteria,
} from '../../shared/validators/password-criteria.validator';
import { passwordsMatch } from '../../shared/validators/passwords-match.validator';
import { uniqueValue } from '../../shared/validators/unique-value.validator';
import {
  USERNAME_RULES_MESSAGE,
  usernameFormat,
} from '../../shared/validators/username-format.validator';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell wave="register">
      @if (registered()) {
        <div class="flex w-full max-w-sm flex-col text-center md:max-w-72" role="status">
          <h1 class="text-2xl font-bold text-black">Check your e-mail</h1>
          <p class="mt-2 text-sm text-black">
            We sent an activation link to <strong class="break-all">{{ registeredEmail() }}</strong>.
            Open it to activate your account.
          </p>
          <p class="mt-2 text-xs text-black/70">The link is valid for 24 hours.</p>
          <a routerLink="/auth/login" class="btn btn-primary mt-6 w-full rounded-lg">
            Back to sign in
          </a>
        </div>
      } @else {
      <form
        [formGroup]="form"
        (ngSubmit)="submit()"
        class="flex w-full max-w-sm flex-col md:max-w-72"
        novalidate
      >
        <h1 class="text-center text-2xl font-bold text-black">Register</h1>
        <p class="mt-2 mb-8 text-center text-sm text-black">Create an account</p>

        <div class="flex flex-col gap-1">
          <label for="username" class="ml-1 text-xs font-medium text-black">Username</label>
          <input
            id="username"
            type="text"
            formControlName="username"
            autocomplete="username"
            placeholder="zoki123"
            class="input h-11 w-full rounded-lg border-[#E8D8C8] bg-transparent text-sm placeholder:text-base-content/30"
          />
          @if (form.controls.username.pending) {
            <p class="ml-1 text-xs text-base-content/60" role="status">Checking username…</p>
          } @else if (form.controls.username.hasError('usernameTaken')) {
            <p class="ml-1 text-xs text-error">This username is already taken.</p>
          } @else if (form.controls.username.touched && form.controls.username.invalid) {
            <p class="ml-1 text-xs text-error">
              {{
                form.controls.username.hasError('required')
                  ? 'Username is required.'
                  : usernameRules
              }}
            </p>
          }
        </div>

        <div class="mt-5 flex flex-col gap-1">
          <label for="email" class="ml-1 text-xs font-medium text-black">Email</label>
          <input
            id="email"
            type="email"
            formControlName="email"
            autocomplete="email"
            placeholder="zoki@example.com"
            class="input h-11 w-full rounded-lg border-[#E8D8C8] bg-transparent text-sm placeholder:text-base-content/30"
          />
          @if (form.controls.email.pending) {
            <p class="ml-1 text-xs text-base-content/60" role="status">Checking email…</p>
          } @else if (form.controls.email.hasError('emailTaken')) {
            <p class="ml-1 text-xs text-error">An account with this e-mail is already registered.</p>
          } @else if (form.controls.email.touched && form.controls.email.invalid) {
            <p class="ml-1 text-xs text-error">
              {{
                form.controls.email.hasError('required')
                  ? 'Email is required.'
                  : 'Enter a valid email address.'
              }}
            </p>
          }
        </div>

        <div class="mt-5 flex flex-col gap-1">
          <label for="password" class="ml-1 text-xs font-medium text-black">Password</label>
          <input
            id="password"
            type="password"
            formControlName="password"
            autocomplete="new-password"
            placeholder="Enter password"
            class="input h-11 w-full rounded-lg border-[#E8D8C8] bg-transparent text-sm placeholder:text-base-content/30"
          />
          @if (form.controls.password.touched && form.controls.password.invalid) {
            <p class="ml-1 text-xs text-error">
              {{
                form.controls.password.hasError('required')
                  ? 'Password is required.'
                  : passwordRules
              }}
            </p>
          } @else {
            <p class="ml-1 text-xs text-base-content/60">{{ passwordRules }}</p>
          }
        </div>

        <div class="mt-5 flex flex-col gap-1">
          <label for="confirmPassword" class="ml-1 text-xs font-medium text-black">
            Confirm password
          </label>
          <input
            id="confirmPassword"
            type="password"
            formControlName="confirmPassword"
            autocomplete="new-password"
            placeholder="Re-enter password"
            class="input h-11 w-full rounded-lg border-[#E8D8C8] bg-transparent text-sm placeholder:text-base-content/30"
          />
          @if (form.controls.confirmPassword.touched) {
            @if (form.controls.confirmPassword.hasError('required')) {
              <p class="ml-1 text-xs text-error">Please confirm your password.</p>
            } @else if (form.hasError('mismatch')) {
              <p class="ml-1 text-xs text-error">Passwords do not match.</p>
            }
          }
        </div>

        @if (error()) {
          <div class="alert alert-error mt-4 py-2 text-sm" role="alert">
            <span>{{ error() }}</span>
          </div>
        }

        <button
          type="submit"
          class="btn btn-primary mt-6 w-full rounded-lg"
          [disabled]="loading() || form.pending"
        >
          Register
        </button>

        <p class="mt-5 text-center text-xs text-base-content/70">
          Already have an account?
          <a routerLink="/auth/login" class="font-medium text-base-content hover:underline">
            Sign in.
          </a>
        </p>
      </form>
      }
    </app-auth-shell>
  `,
})
export class RegisterPageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly registration = inject(RegistrationService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly error = signal<string | null>(null);
  protected readonly loading = signal(false);
  protected readonly registered = signal(false);
  protected readonly registeredEmail = signal('');

  protected readonly usernameRules = USERNAME_RULES_MESSAGE;
  protected readonly passwordRules = PASSWORD_RULES_MESSAGE;

  protected readonly form = this.fb.nonNullable.group(
    {
      username: [
        '',
        [notBlank, usernameFormat],
        [uniqueValue((value) => this.registration.isUsernameAvailable(value), 'usernameTaken')],
      ],
      email: [
        '',
        [Validators.required, Validators.maxLength(254), emailFormat],
        [uniqueValue((value) => this.registration.isEmailAvailable(value), 'emailTaken')],
      ],
      password: ['', [Validators.required, passwordCriteria]],
      confirmPassword: ['', Validators.required],
    },
    { validators: passwordsMatch },
  );

  constructor() {
    // the error message disappears as soon as the user starts correcting the form
    this.form.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.error.set(null));
  }

  protected submit(): void {
    // wait for the uniqueness checks that are still running
    if (this.loading() || this.form.pending) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { username, email, password } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set(null);

    const request = { username: username.trim(), email: email.trim(), password };

    this.registration.register(request).subscribe({
      next: (response) => {
        this.loading.set(false);
        this.registeredEmail.set(response.email);
        this.registered.set(true);
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(err, 'Registration failed. Please try again.'));
      },
    });
  }
}
