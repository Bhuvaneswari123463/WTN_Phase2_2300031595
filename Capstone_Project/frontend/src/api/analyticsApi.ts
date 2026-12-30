import { httpClient } from './httpClient';

export interface NamedCount {
  label: string;
  value: number;
}

export interface DateRangeParams {
  startDate?: string;
  endDate?: string;
}

export interface UserAnalyticsResponse {
  totalUsers: number;
  studentsCount: number;
  instructorsCount: number;
  adminsCount: number;
  activeUsersCount: number;
  inactiveUsersCount: number;
  pendingInstructorApprovals: number;
  approvedInstructors: number;
  rejectedInstructors: number;
  roleDistribution: NamedCount[];
  statusDistribution: NamedCount[];
  instructorApprovalDistribution: NamedCount[];
  registrationTrend: { date: string; count: number }[];
  startDate: string | null;
  endDate: string | null;
}

export interface CourseAnalyticsResponse {
  totalCourses: number;
  publishedCourses: number;
  draftCourses: number;
  archivedCourses: number;
  averageRating: number;
  totalRatings: number;
  statusDistribution: NamedCount[];
  categoryDistribution: NamedCount[];
  difficultyDistribution: NamedCount[];
  topRatedCourses: {
    courseId: string;
    title: string;
    slug: string;
    instructorName: string;
    categoryName: string;
    status: string;
    averageRating: number;
    ratingCount: number;
    publishedLessonCount: number;
  }[];
  courses: {
    courseId: string;
    title: string;
    slug: string;
    categoryName: string;
    difficulty: string;
    status: string;
    averageRating: number;
    ratingCount: number;
    publishedLessonCount: number;
    createdAt: string | null;
  }[];
  startDate: string | null;
  endDate: string | null;
}

export interface CourseProgressItem {
  enrollmentId: string;
  courseId: string;
  courseTitle: string;
  instructorName: string;
  status: string;
  progressPercentage: number;
  lessonProgressPercentage: number;
  completedLessons: number;
  totalLessons: number;
  completedAssignments: number;
  totalAssignments: number;
  completedQuizzes: number;
  totalQuizzes: number;
  enrolledAt: string | null;
  lastAccessedAt: string | null;
  completedAt: string | null;
}

export interface StudentEnrollmentAnalyticsResponse {
  totalEnrolledCourses: number;
  activeCourses: number;
  completedCourses: number;
  cancelledCourses: number;
  averageCourseProgress: number;
  totalCompletedLessons: number;
  totalRequiredLessons: number;
  totalCompletedAssignments: number;
  totalRequiredAssignments: number;
  totalCompletedQuizzes: number;
  totalRequiredQuizzes: number;
  courseProgress: CourseProgressItem[];
  weeklyActivity: { date: string; lessonsCompleted: number }[];
  statusDistribution: NamedCount[];
  requiredActivitySummary: NamedCount[];
  recentActivity: {
    type: string;
    courseId: string;
    courseTitle: string;
    description: string;
    occurredAt: string | null;
  }[];
  startDate: string | null;
  endDate: string | null;
}

export interface CourseEnrollmentMetric {
  courseId: string;
  courseTitle: string;
  totalEnrollments: number;
  activeStudents: number;
  completedStudents: number;
  cancelledEnrollments: number;
  averageProgress: number;
  completionRate: number;
  averageRating: number;
  reviewCount: number;
}

export interface StudentPerformanceRow {
  enrollmentId: string;
  studentId: string;
  studentName: string;
  courseId: string;
  courseTitle: string;
  enrolledAt: string | null;
  lessonProgressPercentage: number;
  completedLessons: number;
  totalLessons: number;
  completedAssignments: number;
  totalAssignments: number;
  completedQuizzes: number;
  totalQuizzes: number;
  overallProgressPercentage: number;
  status: string;
  lastAccessedAt: string | null;
  completedAt: string | null;
}

export interface AttentionStudentItem {
  enrollmentId: string;
  studentId: string;
  studentName: string;
  courseId: string;
  courseTitle: string;
  progressPercentage: number;
  lastAccessedAt: string | null;
  reason: string;
}

export interface InstructorEnrollmentAnalyticsResponse {
  selectedCourseId: string | null;
  totalEnrollments: number;
  uniqueStudents: number;
  activeEnrollments: number;
  completedEnrollments: number;
  cancelledEnrollments: number;
  completionRate: number;
  averageProgress: number;
  averageRating: number;
  totalReviews: number;
  completionRateFormula: string;
  enrollmentTrend: { date: string; enrollments: number; completions: number }[];
  byCourse: CourseEnrollmentMetric[];
  progressDistribution: NamedCount[];
  ratingDistribution: NamedCount[];
  studentPerformance: StudentPerformanceRow[];
  studentsRequiringAttention: AttentionStudentItem[];
  startDate: string | null;
  endDate: string | null;
}

export interface AdminEnrollmentAnalyticsResponse {
  totalEnrollments: number;
  uniqueStudents: number;
  activeEnrollments: number;
  completedEnrollments: number;
  cancelledEnrollments: number;
  completionRate: number;
  averageProgress: number;
  averageRating: number;
  totalReviews: number;
  completionRateFormula: string;
  enrollmentTrend: { date: string; enrollments: number; completions: number }[];
  statusDistribution: NamedCount[];
  progressDistribution: NamedCount[];
  ratingDistribution: NamedCount[];
  topCourses: CourseEnrollmentMetric[];
  startDate: string | null;
  endDate: string | null;
}

export interface StudentAssessmentAnalyticsResponse {
  totalAssignmentsSubmitted: number;
  pendingAssignments: number;
  gradedAssignments: number;
  passedAssignments: number;
  averageAssignmentScore: number;
  totalQuizAttempts: number;
  passedQuizzes: number;
  averageQuizScore: number;
  assignmentPerformance: {
    assignmentId: string;
    title: string;
    courseId: string;
    percentage: number;
    passed: boolean | null;
    status: string;
    submittedAt: string | null;
  }[];
  quizPerformance: {
    quizId: string;
    title: string;
    courseId: string;
    attemptNumber: number;
    percentage: number;
    passed: boolean | null;
    submittedAt: string | null;
  }[];
  submissionStatusDistribution: NamedCount[];
  recentActivity: {
    type: string;
    courseId: string;
    title: string;
    detail: string;
    occurredAt: string | null;
  }[];
  startDate: string | null;
  endDate: string | null;
}

export interface QuizComparisonItem {
  quizId: string;
  title: string;
  courseId: string;
  attemptsCount: number;
  averagePercentage: number;
  passRate: number;
}

export interface InstructorAssessmentAnalyticsResponse {
  selectedCourseId: string | null;
  totalAssignments: number;
  totalQuizzes: number;
  totalSubmissions: number;
  pendingGrading: number;
  gradedSubmissions: number;
  passedSubmissions: number;
  assignmentPassRate: number;
  totalQuizAttempts: number;
  quizPassRate: number;
  averageQuizScore: number;
  submissionStatusDistribution: NamedCount[];
  quizComparison: QuizComparisonItem[];
  startDate: string | null;
  endDate: string | null;
}

export interface AdminAssessmentAnalyticsResponse {
  totalAssignments: number;
  publishedAssignments: number;
  totalQuizzes: number;
  publishedQuizzes: number;
  totalSubmissions: number;
  pendingGrading: number;
  gradedSubmissions: number;
  assignmentPassRate: number;
  totalQuizAttempts: number;
  quizPassRate: number;
  averageQuizScore: number;
  submissionStatusDistribution: NamedCount[];
  topQuizzes: QuizComparisonItem[];
  startDate: string | null;
  endDate: string | null;
}

export interface CertificateAnalyticsResponse {
  totalCertificates: number;
  issuedCount: number;
  revokedCount: number;
  statusDistribution: NamedCount[];
  issuanceTrend: { date: string; issued: number; revoked: number }[];
  recentCertificates: {
    id: string;
    certificateNumber: string;
    studentName: string;
    courseId: string;
    courseTitle: string;
    status: string;
    issuedAt: string | null;
  }[];
  startDate: string | null;
  endDate: string | null;
}

function cleanParams(params?: object): Record<string, string> | undefined {
  if (!params) return undefined;
  const out: Record<string, string> = {};
  for (const [k, v] of Object.entries(params)) {
    if (typeof v === 'string' && v.trim()) out[k] = v.trim();
  }
  return Object.keys(out).length > 0 ? out : undefined;
}

export async function downloadCsvReport(url: string, filename: string, params?: object) {
  const response = await httpClient.get<Blob>(url, {
    params: cleanParams(params),
    responseType: 'blob',
  });
  const blobUrl = window.URL.createObjectURL(new Blob([response.data], { type: 'text/csv;charset=utf-8;' }));
  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.URL.revokeObjectURL(blobUrl);
}

export const analyticsApi = {
  // Student
  studentEnrollments: (range?: DateRangeParams) =>
    httpClient.get<StudentEnrollmentAnalyticsResponse>('/enrollments/analytics/me', { params: cleanParams(range) }).then((r) => r.data),
  studentAssessments: (range?: DateRangeParams) =>
    httpClient.get<StudentAssessmentAnalyticsResponse>('/assessments/analytics/me', { params: cleanParams(range) }).then((r) => r.data),
  studentCertificates: (range?: DateRangeParams) =>
    httpClient.get<CertificateAnalyticsResponse>('/certificates/analytics/me', { params: cleanParams(range) }).then((r) => r.data),

  // Instructor
  instructorCourses: (range?: DateRangeParams) =>
    httpClient.get<CourseAnalyticsResponse>('/courses/instructor/analytics', { params: cleanParams(range) }).then((r) => r.data),
  instructorEnrollments: (range?: DateRangeParams, courseId?: string) =>
    httpClient.get<InstructorEnrollmentAnalyticsResponse>('/enrollments/analytics/instructor', {
      params: cleanParams({ ...range, courseId }),
    }).then((r) => r.data),
  instructorAssessments: (range?: DateRangeParams, courseId?: string) =>
    httpClient.get<InstructorAssessmentAnalyticsResponse>('/assessments/analytics/instructor', {
      params: cleanParams({ ...range, courseId }),
    }).then((r) => r.data),

  // Admin
  adminUsers: (range?: DateRangeParams) =>
    httpClient.get<UserAnalyticsResponse>('/users/admin/analytics', { params: cleanParams(range) }).then((r) => r.data),
  adminCourses: (range?: DateRangeParams) =>
    httpClient.get<CourseAnalyticsResponse>('/courses/admin/analytics', { params: cleanParams(range) }).then((r) => r.data),
  adminEnrollments: (range?: DateRangeParams) =>
    httpClient.get<AdminEnrollmentAnalyticsResponse>('/enrollments/analytics/admin', { params: cleanParams(range) }).then((r) => r.data),
  adminAssessments: (range?: DateRangeParams) =>
    httpClient.get<AdminAssessmentAnalyticsResponse>('/assessments/analytics/admin', { params: cleanParams(range) }).then((r) => r.data),
  adminCertificates: (range?: DateRangeParams) =>
    httpClient.get<CertificateAnalyticsResponse>('/certificates/analytics/admin', { params: cleanParams(range) }).then((r) => r.data),
};
