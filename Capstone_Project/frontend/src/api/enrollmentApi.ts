import { httpClient } from './httpClient';
import type { PageResponse } from '../types/auth';
import type {
  AdminEnrollmentStats,
  CourseEnrollmentStats,
  CourseReview,
  CourseReviewsPage,
  CourseStudent,
  Enrollment,
  EnrollmentStatus,
  EnrollmentStatusCheck,
  ResumeLearningInfo,
} from '../types/enrollment';

export const enrollmentApi = {
  async enroll(courseId: string): Promise<Enrollment> {
    const { data } = await httpClient.post<Enrollment>('/enrollments', { courseId });
    return data;
  },

  async getCourseStatus(courseId: string): Promise<EnrollmentStatusCheck> {
    const { data } = await httpClient.get<EnrollmentStatusCheck>(`/enrollments/course/${courseId}/status`);
    return data;
  },

  async getMyCourses(params: {
    status?: EnrollmentStatus | '';
    q?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<Enrollment>> {
    const { data } = await httpClient.get<PageResponse<Enrollment>>('/enrollments/my-courses', {
      params: {
        status: params.status || undefined,
        q: params.q || undefined,
        page: params.page ?? 0,
        size: params.size ?? 12,
      },
    });
    return data;
  },

  async resumeLearning(courseId: string): Promise<ResumeLearningInfo> {
    const { data } = await httpClient.get<ResumeLearningInfo>(`/enrollments/course/${courseId}/resume`);
    return data;
  },

  async cancelEnrollment(enrollmentId: string, reason?: string): Promise<Enrollment> {
    const { data } = await httpClient.patch<Enrollment>(`/enrollments/${enrollmentId}/cancel`, {
      reason: reason || undefined,
    });
    return data;
  },

  // Reviews
  async getCourseReviews(
    courseId: string,
    params?: { rating?: number; page?: number; size?: number },
  ): Promise<CourseReviewsPage> {
    const { data } = await httpClient.get<CourseReviewsPage>(`/enrollments/courses/${courseId}/reviews`, {
      params: {
        rating: params?.rating || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 10,
      },
    });
    return data;
  },

  async submitReview(courseId: string, rating: number, comment?: string): Promise<CourseReview> {
    const { data } = await httpClient.post<CourseReview>(`/enrollments/courses/${courseId}/reviews`, {
      rating,
      comment: comment?.trim() || undefined,
    });
    return data;
  },

  async updateReview(reviewId: string, rating: number, comment?: string): Promise<CourseReview> {
    const { data } = await httpClient.put<CourseReview>(`/enrollments/reviews/${reviewId}`, {
      rating,
      comment: comment?.trim() || undefined,
    });
    return data;
  },

  async deleteReview(reviewId: string): Promise<void> {
    await httpClient.delete(`/enrollments/reviews/${reviewId}`);
  },

  async replyToReview(reviewId: string, replyText: string): Promise<CourseReview> {
    const { data } = await httpClient.post<CourseReview>(`/enrollments/reviews/${reviewId}/reply`, {
      replyText,
    });
    return data;
  },

  // Instructor
  async getCourseStudents(
    courseId: string,
    params?: { status?: EnrollmentStatus | ''; q?: string; page?: number; size?: number },
  ): Promise<PageResponse<CourseStudent>> {
    const { data } = await httpClient.get<PageResponse<CourseStudent>>(
      `/enrollments/course/${courseId}/students`,
      {
        params: {
          status: params?.status || undefined,
          q: params?.q || undefined,
          page: params?.page ?? 0,
          size: params?.size ?? 20,
        },
      },
    );
    return data;
  },

  async getInstructorStatistics(): Promise<{
    totalEnrollments: number;
    activeEnrollments: number;
    completedEnrollments: number;
    cancelledEnrollments: number;
  }> {
    const { data } = await httpClient.get('/enrollments/instructor/courses/statistics');
    return data;
  },

  async getCourseStatistics(courseId: string): Promise<CourseEnrollmentStats> {
    const { data } = await httpClient.get<CourseEnrollmentStats>(
      `/enrollments/course/${courseId}/statistics`,
    );
    return data;
  },

  async getInstructorReviews(params?: {
    courseId?: string;
    rating?: number;
    page?: number;
    size?: number;
  }): Promise<PageResponse<CourseReview>> {
    const { data } = await httpClient.get<PageResponse<CourseReview>>('/enrollments/instructor/reviews', {
      params: {
        courseId: params?.courseId || undefined,
        rating: params?.rating || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 20,
      },
    });
    return data;
  },

  // Admin
  async getAdminEnrollments(params?: {
    status?: EnrollmentStatus | '';
    q?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<Enrollment>> {
    const { data } = await httpClient.get<PageResponse<Enrollment>>('/enrollments/admin', {
      params: {
        status: params?.status || undefined,
        q: params?.q || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 20,
      },
    });
    return data;
  },

  async getAdminStatistics(): Promise<AdminEnrollmentStats> {
    const { data } = await httpClient.get<AdminEnrollmentStats>('/enrollments/admin/statistics');
    return data;
  },
};
