export type Role = 'USER' | 'ADMIN';

export interface AdminUser {
  id: number;
  username: string;
  email: string;
  role: Role;
  enabled: boolean; // account activated
}
