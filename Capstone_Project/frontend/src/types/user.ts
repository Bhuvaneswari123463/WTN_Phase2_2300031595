import type { AccountStatus, PageResponse, UserRole } from './auth';

export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface StudentProfileDetails {
  education: string | null;
  interests: string | null;
  createdAt: string;
}

export interface InstructorProfileDetails {
  expertise: string | null;
  qualification: string | null;
  yearsOfExperience: number | null;
  approvalStatus: ApprovalStatus;
  reviewNote: string | null;
  reviewedAt: string | null;
}

export interface UserProfile {
  userId: string;
  email: string;
  fullName: string;
  phoneNumber: string | null;
  role: UserRole;
  accountStatus: AccountStatus;
  instructorApproved: boolean;
  headline: string | null;
  bio: string | null;
  avatarUrl: string | null;
  websiteUrl: string | null;
  linkedinUrl: string | null;
  timezone: string;
  emailNotifications: boolean;
  studentProfile: StudentProfileDetails | null;
  instructorProfile: InstructorProfileDetails | null;
  createdAt: string;
  updatedAt: string;
}

export interface PublicInstructorProfile {
  userId: string;
  fullName: string;
  headline: string | null;
  bio: string | null;
  avatarUrl: string | null;
  websiteUrl: string | null;
  linkedinUrl: string | null;
  expertise: string | null;
  qualification: string | null;
  yearsOfExperience: number | null;
  approvalStatus: ApprovalStatus;
}

export interface UpdateMyProfilePayload {
  fullName: string;
  phoneNumber?: string;
  headline?: string;
  bio?: string;
  avatarUrl?: string;
  websiteUrl?: string;
  linkedinUrl?: string;
  timezone?: string;
  emailNotifications?: boolean;
  education?: string;
  interests?: string;
  expertise?: string;
  qualification?: string;
  yearsOfExperience?: number | null;
}

export interface AvatarUploadResponse {
  assetId: string;
  avatarUrl: string;
  contentType: string;
  fileSizeBytes: number;
}

export type AdminUserPage = PageResponse<UserProfile>;
