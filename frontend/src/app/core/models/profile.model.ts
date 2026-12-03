import { Role } from './user.model';

export interface Region {
  code: string | null;
  country: string;
  name: string;
  latitude: number;
  longitude: number;
}

export interface Profile {
  id: number;
  username: string;
  email: string | null; // only on your own profile
  bio: string | null;
  region: Region | null;
  profilePictureUrl: string | null; // path on the backend, use fileUrl()
  publishedRecipes: number;
  role: Role;
  own: boolean;
}

export interface UpdateProfileRequest {
  bio: string | null;
  regionCode: string | null;
}

export const BIO_MAX_LENGTH = 1000;
export const PICTURE_MAX_BYTES = 5 * 1024 * 1024;
export const PICTURE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

export function regionLabel(region: Region | null): string | null {
  if (!region) return null;
  return region.name === region.country ? region.name : `${region.name}, ${region.country}`;
}
