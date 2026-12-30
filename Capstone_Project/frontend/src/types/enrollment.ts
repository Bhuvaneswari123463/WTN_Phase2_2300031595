export type EnrollmentStatus = 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

export interface Enrollment {
  id: string;
  studentId: string;
  studentName: string;
  courseId: string;
  courseTitle: string;
  courseSlug: string | null;
  courseThumbnailUrl: string | null;
  instructorId: string;
  instructorName: string;
  status: EnrollmentStatus;
  completedLessonsCount: number;
  totalLessonsSnapshot: number;
  completedAssignmentsCount: number;
  totalAssignmentsSnapshot: number;
  completedQuizzesCount: number;
  totalQuizzesSnapshot: number;
  lessonProgressPercentage: number;
  progressPercentage: number;
  assessmentsSynced: boolean;
  lastAccessedLessonId: string | null;
  lastAccessedAt: string | null;
  enrolledAt: string;
  cancelledAt: string | null;
  completedAt: string | null;
  updatedAt: string;
  canCancel: boolean;
}

export interface EnrollmentStatusCheck {
  enrolled: boolean;
  eligible: boolean;
  status: EnrollmentStatus | null;
  enrollmentId: string | null;
  progressPercentage: number;
  reason: string;
}

export interface ResumeLearningInfo {
  enrollmentId: string;
  courseId: string;
  courseTitle: string;
  lastAccessedLessonId: string | null;
  progressPercentage: number;
  contentReady: boolean;
  message: string;
}

export interface CourseStudent {
  enrollmentId: string;
  studentId: string;
  studentName: string;
  status: EnrollmentStatus;
  progressPercentage: number;
  completedLessonsCount: number;
  totalLessonsSnapshot: number;
  enrolledAt: string;
  lastAccessedAt: string | null;
}

export interface CourseEnrollmentStats {
  courseId: string;
  totalEnrollments: number;
  activeEnrollments: number;
  completedEnrollments: number;
  cancelledEnrollments: number;
  averageProgressPercentage: number;
  averageRating: number;
  ratingCount: number;
}

export interface AdminEnrollmentStats {
  totalEnrollments: number;
  activeEnrollments: number;
  completedEnrollments: number;
  cancelledEnrollments: number;
  totalActiveReviews: number;
  pendingRatingSyncs: number;
}

export interface ReviewReply {
  id: string;
  instructorId: string;
  instructorName: string;
  replyText: string;
  createdAt: string;
  updatedAt: string;
}

export interface CourseReview {
  id: string;
  courseId: string;
  studentId: string;
  studentName: string;
  rating: number;
  comment: string | null;
  reply: ReviewReply | null;
  createdAt: string;
  updatedAt: string;
}

export interface CourseReviewsPage {
  courseId: string;
  averageRating: number;
  ratingCount: number;
  distribution: Record<string, number>;
  reviews: {
    content: CourseReview[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
    first: boolean;
    last: boolean;
    sort: string;
  };
}
