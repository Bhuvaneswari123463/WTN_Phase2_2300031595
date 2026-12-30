import { httpClient, readCookie } from './httpClient';
import type {
  AccountStatus,
  AccountSummary,
  AuthResponse,
  ChangePasswordPayload,
  LoginPayload,
  MessageResponse,
  PageResponse,
  RegisterPayload,
  ResetPasswordPayload,
  UserRole,
} from '../types/auth';

export const authApi = {
  async register(payload: RegisterPayload): Promise<AuthResponse> {
    const { data } = await httpClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  async login(payload: LoginPayload): Promise<AuthResponse> {
    const { data } = await httpClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  async logout(): Promise<void> {
    const csrf = readCookie('ls_csrf');
    await httpClient.post(
      '/auth/logout',
      undefined,
      csrf ? { headers: { 'X-CSRF-Token': csrf } } : undefined,
    );
  },

  async me(): Promise<AccountSummary> {
    const { data } = await httpClient.get<AccountSummary>('/auth/me');
    return data;
  },

  async forgotPassword(email: string): Promise<MessageResponse> {
    const { data } = await httpClient.post<MessageResponse>('/auth/forgot-password', { email });
    return data;
  },

  async resetPassword(payload: ResetPasswordPayload): Promise<MessageResponse> {
    const { data } = await httpClient.post<MessageResponse>('/auth/reset-password', payload);
    return data;
  },

  async changePassword(payload: ChangePasswordPayload): Promise<MessageResponse> {
    const { data } = await httpClient.put<MessageResponse>('/auth/change-password', payload);
    return data;
  },

  async listAccounts(params: {
    role?: UserRole | '';
    status?: AccountStatus | '';
    search?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<AccountSummary>> {
    const cleanParams: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 10,
      sort: 'createdAt,desc',
    };
    if (params.role) cleanParams.role = params.role;
    if (params.status) cleanParams.status = params.status;
    if (params.search?.trim()) cleanParams.search = params.search.trim();

    const { data } = await httpClient.get<PageResponse<AccountSummary>>('/auth/admin/accounts', {
      params: cleanParams,
    });
    return data;
  },

  async updateAccountStatus(accountId: string, status: AccountStatus): Promise<AccountSummary> {
    const { data } = await httpClient.patch<AccountSummary>(
      `/auth/admin/accounts/${accountId}/status`,
      { status },
    );
    return data;
  },

  async updateInstructorApproval(accountId: string, approved: boolean): Promise<AccountSummary> {
    const { data } = await httpClient.patch<AccountSummary>(
      `/auth/admin/accounts/${accountId}/instructor-approval`,
      { approved },
    );
    return data;
  },
};
