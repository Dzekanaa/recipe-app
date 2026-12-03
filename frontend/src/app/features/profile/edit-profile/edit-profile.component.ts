import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable, catchError, finalize, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { apiErrorMessage, fileUrl } from '../../../core/api';
import {
  BIO_MAX_LENGTH,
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
