import { httpClient } from './httpClient';

export type CertificateStatus = 'ISSUED' | 'REVOKED';

export interface CertificateRecord {
  id: string;
  certificateNumber: string;
  verificationCode: string;
  studentId: string;
  studentName: string;
  courseId: string;
  courseTitle: string;
  instructorName: string;
  enrollmentId: string;
  completionDate: string;
  issuedAt: string;
  status: CertificateStatus;
  revokedReason: string | null;
  revokedAt: string | null;
  pdfSizeBytes: number;
  notificationSent: boolean;
  verificationUrl: string;
  downloadUrl: string;
  createdAt: string;
  updatedAt: string;
}

export interface CertificateEligibility {
  courseId: string;
  eligible: boolean;
  alreadyIssued: boolean;
  certificateId: string | null;
  certificateNumber: string | null;
  status: string | null;
  completedLessons: number;
  totalRequiredLessons: number;
  completedAssignments: number;
  totalRequiredAssignments: number;
  completedQuizzes: number;
  totalRequiredQuizzes: number;
  progressPercentage: number;
  completedAt: string | null;
  reason: string;
}

export interface PublicVerificationResult {
  valid: boolean;
  status: 'ISSUED' | 'REVOKED' | 'INVALID';
  certificateNumber: string | null;
  verificationCode: string | null;
  studentName: string | null;
  courseTitle: string | null;
  instructorName: string | null;
  completionDate: string | null;
  issuedAt: string | null;
  revokedAt: string | null;
  revokedReason: string | null;
  message: string;
}

export interface AdminCertificateStats {
  totalCertificates: number;
  issuedCertificates: number;
  revokedCertificates: number;
}

export interface PageResult<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export const certificateApi = {
  checkEligibility: async (courseId: string, autoIssue = false) =>
    (await httpClient.get<CertificateEligibility>(`/certificates/eligibility/${courseId}`, {
      params: { autoIssue },
    })).data,

  issue: async (courseId: string) =>
    (await httpClient.post<CertificateRecord>('/certificates/issue', { courseId })).data,

  myCertificates: async (page = 0, size = 20) =>
    (await httpClient.get<PageResult<CertificateRecord>>('/certificates/my-certificates', {
      params: { page, size },
    })).data,

  verifyPublic: async (identifier: string) =>
    (await httpClient.get<PublicVerificationResult>(`/certificates/verify/${encodeURIComponent(identifier.trim())}`)).data,

  downloadPdfBlob: async (certificateId: string) =>
    (await httpClient.get(`/certificates/${certificateId}/download`, { responseType: 'blob' })).data as Blob,

  downloadPdf: async (certificateId: string, filename: string) => {
    const blob = await certificateApi.downloadPdfBlob(certificateId);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  },

  adminList: async (params?: { status?: CertificateStatus | ''; q?: string; page?: number; size?: number }) =>
    (await httpClient.get<PageResult<CertificateRecord>>('/certificates/admin', {
      params: {
        status: params?.status || undefined,
        q: params?.q || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 20,
      },
    })).data,

  adminStats: async () =>
    (await httpClient.get<AdminCertificateStats>('/certificates/admin/statistics')).data,

  revoke: async (certificateId: string, reason: string) =>
    (await httpClient.patch<CertificateRecord>(`/certificates/admin/${certificateId}/revoke`, { reason })).data,
};
