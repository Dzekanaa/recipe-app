import { Role } from './user.model';

// "username" may be the username or the e-mail address (the backend accepts both)
export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  username: string;
  role: Role;
}
