import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable, catchError, finalize, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { apiErrorMessage, fileUrl } from '../../../core/api';
import {
  BIO_MAX_LENGTH,
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
  PICTURE_MAX_BYTES,
  PICTURE_TYPES,
  Profile,
  Region,
} from '../../../core/models/profile.model';
import { ToastService } from '../../../core/services/toast.service';
import { ProfileService } from '../profile.service';

interface RegionGroup {
  country: string;
  regions: Region[];
}

// group validator: "new password" and "confirm password" must be the same
function newPasswordsMatch(group: AbstractControl): ValidationErrors | null {
  const newPassword = group.get('newPassword')?.value;
  const confirm = group.get('confirmPassword')?.value;
  return newPassword && confirm && newPassword !== confirm ? { passwordsMismatch: true } : null;
}

@Component({
  selector: 'app-edit-profile',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './edit-profile.component.html',
})
export class EditProfileComponent {
  private readonly api = inject(ProfileService);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);

  protected readonly bioMax = BIO_MAX_LENGTH;
  protected readonly accept = PICTURE_TYPES.join(',');

  protected readonly profile = signal<Profile | null>(null);
  protected readonly regions = signal<Region[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly saveError = signal<string | null>(null);

  protected readonly form = new FormGroup({
    bio: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(BIO_MAX_LENGTH)] }),
    regionCode: new FormControl('', { nonNullable: true }),
  });

  // ------------------------------------------------------- change password
  // separate form and request: PUT /api/users/me/password
  protected readonly passwordMinLength = PASSWORD_MIN_LENGTH;
  protected readonly passwordForm = new FormGroup(
    {
      currentPassword: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
      newPassword: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(PASSWORD_MIN_LENGTH),
          Validators.maxLength(PASSWORD_MAX_LENGTH),
        ],
      }),
      confirmPassword: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    },
    { validators: newPasswordsMatch },
  );
  protected readonly changingPassword = signal(false);
  protected readonly passwordSaveError = signal<string | null>(null);
  protected readonly passwordChanged = signal(false);

  protected readonly bioLength = toSignal(this.form.controls.bio.valueChanges.pipe(map((v) => v.length)), {
    initialValue: 0,
  });

  // ---------------------------------------------------------------- picture
  protected readonly newPicture = signal<File | null>(null);
  protected readonly newPictureUrl = signal<string | null>(null); // local preview (blob: URL)
  protected readonly removePicture = signal(false);
  protected readonly pictureError = signal<string | null>(null);

  protected readonly shownPicture = computed(() => {
    if (this.newPictureUrl()) return this.newPictureUrl();
    if (this.removePicture()) return null;
    return fileUrl(this.profile()?.profilePictureUrl);
  });
  protected readonly hasSavedPicture = computed(() => !!this.profile()?.profilePictureUrl);
  protected readonly initial = computed(() => this.profile()?.username.charAt(0).toUpperCase() ?? '?');

  // regions grouped by country for <optgroup>
  protected readonly regionGroups = computed<RegionGroup[]>(() => {
    const groups = new Map<string, Region[]>();
    for (const r of this.regions()) {
      groups.set(r.country, [...(groups.get(r.country) ?? []), r]);
    }
    return [...groups].map(([country, regions]) => ({ country, regions }));
  });

  constructor() {
    forkJoin({ profile: this.api.getMe(), regions: this.api.getRegions() }).subscribe({
      next: ({ profile, regions }) => {
        this.profile.set(profile);
        this.regions.set(regions);
        this.form.reset({ bio: profile.bio ?? '', regionCode: profile.region?.code ?? '' });
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(apiErrorMessage(err, 'Could not load your profile.'));
        this.loading.set(false);
      },
    });

    inject(DestroyRef).onDestroy(() => this.revokePreview());
  }

  protected onPictureSelected(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    inputEl.value = ''; // so choosing the same file again still fires (change)
    if (!file) return;

    if (!PICTURE_TYPES.includes(file.type)) {
      this.pictureError.set('Only JPG, PNG and WebP pictures are allowed.');
      return;
    }
    if (file.size > PICTURE_MAX_BYTES) {
      this.pictureError.set('The picture is too large. The maximum size is 5 MB.');
      return;
    }
    this.pictureError.set(null);
    this.revokePreview();
    this.newPicture.set(file);
    this.newPictureUrl.set(URL.createObjectURL(file));
    this.removePicture.set(false);
  }

  protected onRemovePicture(): void {
    this.revokePreview();
    this.newPicture.set(null);
    this.pictureError.set(null);
    this.removePicture.set(this.hasSavedPicture());
  }

  protected onUndoPicture(): void {
    this.revokePreview();
    this.newPicture.set(null);
    this.removePicture.set(false);
    this.pictureError.set(null);
  }

  protected save(): void {
    if (this.saving()) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const { bio, regionCode } = this.form.getRawValue();
    this.saving.set(true);
    this.saveError.set(null);

    this.api
      .update({ bio: bio.trim() || null, regionCode: regionCode || null })
      .pipe(
        switchMap((saved) =>
          this.savePicture(saved).pipe(
            // bio/region are already saved at this point, say exactly what failed
            catchError((err) =>
              throwError(() => `Your profile was saved, but the picture was not: ${apiErrorMessage(err)}`),
            ),
          ),
        ),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: () => {
          this.toasts.success('Profile updated.');
          this.router.navigate(['/profile']);
        },
        error: (err: unknown) => {
          this.saveError.set(typeof err === 'string' ? err : apiErrorMessage(err, 'Could not save your profile.'));
        },
      });
  }

  protected passwordError(field: 'currentPassword' | 'newPassword' | 'confirmPassword'): string | null {
    const control = this.passwordForm.controls[field];
    if (!control.touched) return null;
    if (control.hasError('required')) {
      return field === 'currentPassword'
        ? 'Enter your current password.'
        : field === 'newPassword'
          ? 'Enter a new password.'
          : 'Repeat the new password.';
    }
    if (control.hasError('minlength')) {
      return `The password must have at least ${PASSWORD_MIN_LENGTH} characters.`;
    }
    if (control.hasError('maxlength')) {
      return `The password can have at most ${PASSWORD_MAX_LENGTH} characters.`;
    }
    if (field === 'confirmPassword' && this.passwordForm.hasError('passwordsMismatch')) {
      return 'The passwords do not match.';
    }
    return null;
  }

  protected changePassword(): void {
    if (this.changingPassword()) return;
    this.passwordSaveError.set(null);
    this.passwordChanged.set(false);
    this.passwordForm.markAllAsTouched();
    if (this.passwordForm.invalid) return;

    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    this.changingPassword.set(true);

    this.api
      .changePassword({ currentPassword, newPassword })
      .pipe(finalize(() => this.changingPassword.set(false)))
      .subscribe({
        next: () => {
          this.passwordForm.reset(); // empties the fields and clears "touched"
          this.passwordChanged.set(true);
          this.toasts.success('Password changed.');
        },
        error: (err) => {
          this.passwordSaveError.set(apiErrorMessage(err, 'Could not change the password.'));
        },
      });
  }

  private savePicture(profile: Profile): Observable<Profile> {
    const file = this.newPicture();
    if (file) return this.api.uploadPicture(file);
    if (this.removePicture() && profile.profilePictureUrl) return this.api.deletePicture();
    return of(profile);
  }

  private revokePreview(): void {
    const url = this.newPictureUrl();
    if (url) URL.revokeObjectURL(url);
    this.newPictureUrl.set(null);
  }
}
