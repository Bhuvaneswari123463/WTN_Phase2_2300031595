import { httpClient } from './httpClient';
import type { AccountStatus, UserRole } from '../types/auth';
import type {
  AdminUserPage,
  ApprovalStatus,
  AvatarUploadResponse,
  PublicInstructorProfile,
  UpdateMyProfilePayload,
  UserProfile,
} from '../types/user';

export const userApi = {
  async getMyProfile(): Promise<UserProfile> {
    const { data } = await httpClient.get<UserProfile>('/users/me');
    return data;
  },

  async updateMyProfile(payload: UpdateMyProfilePayload): Promise<UserProfile> {
    const { data } = await httpClient.put<UserProfile>('/users/me', payload);
    return data;
  },

  async uploadAvatar(file: File): Promise<AvatarUploadResponse> {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await httpClient.post<AvatarUploadResponse>('/content/avatars/me', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  async getPublicInstructor(instructorId: string): Promise<PublicInstructorProfile> {
    const { data } = await httpClient.get<PublicInstructorProfile>(`/users/instructors/${instructorId}`);
    return data;
  },

  async listAdminUsers(params: {
    role?: UserRole | '';
    status?: AccountStatus | '';
    approvalStatus?: ApprovalStatus | '';
    search?: string;
    page?: number;
    size?: number;
  }): Promise<AdminUserPage> {
    const clean: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 10,
      sort: 'createdAt,desc',
    };
    if (params.role) clean.role = params.role;
    if (params.status) clean.status = params.status;
    if (params.approvalStatus) clean.approvalStatus = params.approvalStatus;
    if (params.search?.trim()) clean.search = params.search.trim();

    const { data } = await httpClient.get<AdminUserPage>('/users/admin', { params: clean });
    return data;
  },

  async getAdminUser(userId: string): Promise<UserProfile> {
    const { data } = await httpClient.get<UserProfile>(`/users/admin/${userId}`);
    return data;
  },

  async updateApproval(
    userId: string,
    approvalStatus: ApprovalStatus,
    reviewNote?: string,
  ): Promise<unknown> {
    const { data } = await httpClient.patch(`/users/admin/${userId}/approval`, {
      approvalStatus,
      reviewNote: reviewNote?.trim() || undefined,
    });
    return data;
  },

  async updateStatus(userId: string, status: AccountStatus): Promise<unknown> {
    const { data } = await httpClient.patch(`/users/admin/${userId}/status`, { status });
    return data;
  },
};
