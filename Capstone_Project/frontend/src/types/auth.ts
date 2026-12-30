export type UserRole = 'ADMIN' | 'INSTRUCTOR' | 'STUDENT';
export type AccountStatus = 'ACTIVE' | 'DEACTIVATED';

export interface AccountSummary {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  status: AccountStatus;
  instructorApproved: boolean;
  profileProvisioned: boolean;
  lastLoginAt: string | null;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: AccountSummary;
}

export interface MessageResponse {
  message: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  sort: string;
}

export interface FieldErrorDetail {
  field: string;
  message: string;
}

export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error?: string;
  code: string;
  message: string;
  path?: string;
  correlationId?: string;
  fieldErrors?: FieldErrorDetail[];
}

export interface RegisterPayload {
  fullName: string;
  email: string;
  password: string;
  role: 'STUDENT' | 'INSTRUCTOR';
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface ChangePasswordPayload {
  currentPassword: string;
  newPassword: string;
}

export interface ResetPasswordPayload {
  token: string;
  newPassword: string;
}

export function getDashboardPathForRole(role: UserRole): string {
  switch (role) {
    case 'ADMIN':
      return '/admin/dashboard';
    case 'INSTRUCTOR':
      return '/instructor/dashboard';
    case 'STUDENT':
    default:
      return '/student/dashboard';
  }
}
