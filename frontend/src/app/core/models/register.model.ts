import { Role } from './user.model';

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

export interface RegisterResponse {
  username: string;
  email: string;
}

export interface AvailabilityResponse {
  available: boolean;
}

// Same shape as the login response: activating the account also signs the user in.
export interface ActivationResponse {
  token: string;
  username: string;
  role: Role;
}
