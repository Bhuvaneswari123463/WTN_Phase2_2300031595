import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { GuestRoute, ProtectedRoute, RoleRoute } from './components/RouteGuards';
import { LoadingSpinner } from './components/ui/Primitives';
import { AuthProvider, useAuth } from './context/AuthContext';
import { getDashboardPathForRole } from './types/auth';

const HomePage = lazy(() => import('./pages/HomePage').then((m) => ({ default: m.HomePage })));
const LoginPage = lazy(() => import('./pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('./pages/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const ForgotPasswordPage = lazy(() => import('./pages/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })));
const ResetPasswordPage = lazy(() => import('./pages/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })));
const ProfilePage = lazy(() => import('./pages/ProfilePage').then((m) => ({ default: m.ProfilePage })));
const AccountSecurityPage = lazy(() => import('./pages/AccountSecurityPage').then((m) => ({ default: m.AccountSecurityPage })));
const PublicInstructorProfilePage = lazy(() => import('./pages/PublicInstructorProfilePage').then((m) => ({ default: m.PublicInstructorProfilePage })));
const PublicVerifyCertificatePage = lazy(() => import('./pages/PublicVerifyCertificatePage').then((m) => ({ default: m.PublicVerifyCertificatePage })));

const CourseCatalogPage = lazy(() => import('./pages/courses/CourseCatalogPage').then((m) => ({ default: m.CourseCatalogPage })));
const CourseDetailPage = lazy(() => import('./pages/courses/CourseDetailPage').then((m) => ({ default: m.CourseDetailPage })));

const StudentDashboardPage = lazy(() => import('./pages/dashboards/StudentDashboardPage').then((m) => ({ default: m.StudentDashboardPage })));
const InstructorDashboardPage = lazy(() => import('./pages/dashboards/InstructorDashboardPage').then((m) => ({ default: m.InstructorDashboardPage })));
const AdminDashboardPage = lazy(() => import('./pages/dashboards/AdminDashboardPage').then((m) => ({ default: m.AdminDashboardPage })));

const MyLearningPage = lazy(() => import('./pages/student/MyLearningPage').then((m) => ({ default: m.MyLearningPage })));
const StudentAnalyticsPage = lazy(() => import('./pages/student/StudentAnalyticsPage').then((m) => ({ default: m.StudentAnalyticsPage })));
const MyCertificatesPage = lazy(() => import('./pages/student/MyCertificatesPage').then((m) => ({ default: m.MyCertificatesPage })));
const LearningWorkspacePage = lazy(() => import('./pages/student/LearningWorkspacePage').then((m) => ({ default: m.LearningWorkspacePage })));
const StudentCourseAssessmentsPage = lazy(() => import('./pages/student/StudentCourseAssessmentsPage').then((m) => ({ default: m.StudentCourseAssessmentsPage })));
const QuizAttemptPage = lazy(() => import('./pages/student/QuizAttemptPage').then((m) => ({ default: m.QuizAttemptPage })));

const InstructorCoursesPage = lazy(() => import('./pages/instructor/InstructorCoursesPage').then((m) => ({ default: m.InstructorCoursesPage })));
const CourseEditorPage = lazy(() => import('./pages/instructor/CourseEditorPage').then((m) => ({ default: m.CourseEditorPage })));
const InstructorStudentsPage = lazy(() => import('./pages/instructor/InstructorStudentsPage').then((m) => ({ default: m.InstructorStudentsPage })));
const InstructorAnalyticsPage = lazy(() => import('./pages/instructor/InstructorAnalyticsPage').then((m) => ({ default: m.InstructorAnalyticsPage })));
const InstructorFeedbackPage = lazy(() => import('./pages/instructor/InstructorFeedbackPage').then((m) => ({ default: m.InstructorFeedbackPage })));

const AdminUsersPage = lazy(() => import('./pages/admin/AdminUsersPage').then((m) => ({ default: m.AdminUsersPage })));
const AdminCoursesPage = lazy(() => import('./pages/admin/AdminCoursesPage').then((m) => ({ default: m.AdminCoursesPage })));
const AdminEnrollmentsPage = lazy(() => import('./pages/admin/AdminEnrollmentsPage').then((m) => ({ default: m.AdminEnrollmentsPage })));
const AdminCertificatesPage = lazy(() => import('./pages/admin/AdminCertificatesPage').then((m) => ({ default: m.AdminCertificatesPage })));
const AdminAnalyticsPage = lazy(() => import('./pages/admin/AdminAnalyticsPage').then((m) => ({ default: m.AdminAnalyticsPage })));

function FallbackRedirect() {
  const { user, isAuthenticated, isLoading } = useAuth();
  if (isLoading) return null;
  if (isAuthenticated && user) {
    return <Navigate to={getDashboardPathForRole(user.role)} replace />;
  }
  return <Navigate to="/" replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Suspense fallback={<div className="flex min-h-screen items-center justify-center bg-slate-50"><LoadingSpinner label="Loading LearnSphere..." /></div>}>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/courses" element={<CourseCatalogPage />} />
            <Route path="/courses/:idOrSlug" element={<CourseDetailPage />} />
            <Route path="/instructors/:id" element={<PublicInstructorProfilePage />} />
            <Route path="/verify" element={<PublicVerifyCertificatePage />} />
            <Route path="/verify/:identifier" element={<PublicVerifyCertificatePage />} />

            <Route element={<GuestRoute />}>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage defaultRole="STUDENT" />} />
              <Route path="/register/student" element={<RegisterPage defaultRole="STUDENT" />} />
              <Route path="/register/instructor" element={<RegisterPage defaultRole="INSTRUCTOR" />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
            </Route>

            <Route element={<ProtectedRoute />}>
              <Route path="/profile" element={<ProfilePage />} />
              <Route path="/account/security" element={<AccountSecurityPage />} />

              <Route element={<RoleRoute allowedRoles={['STUDENT']} />}>
                <Route path="/student/dashboard" element={<StudentDashboardPage />} />
                <Route path="/student/my-learning" element={<MyLearningPage />} />
                <Route path="/student/analytics" element={<StudentAnalyticsPage />} />
                <Route path="/student/certificates" element={<MyCertificatesPage />} />
                <Route path="/learn/:courseId" element={<LearningWorkspacePage />} />
                <Route path="/learn/:courseId/assessments" element={<StudentCourseAssessmentsPage />} />
                <Route path="/courses/:courseId/quizzes/:quizId/attempt" element={<QuizAttemptPage />} />
              </Route>

              <Route element={<RoleRoute allowedRoles={['INSTRUCTOR']} />}>
                <Route path="/instructor/dashboard" element={<InstructorDashboardPage />} />
                <Route path="/instructor/courses" element={<InstructorCoursesPage />} />
                <Route path="/instructor/courses/new" element={<CourseEditorPage />} />
                <Route path="/instructor/courses/:courseId/edit" element={<CourseEditorPage />} />
                <Route path="/instructor/students" element={<InstructorStudentsPage />} />
                <Route path="/instructor/analytics" element={<InstructorAnalyticsPage />} />
                <Route path="/instructor/feedback" element={<InstructorFeedbackPage />} />
              </Route>

              <Route element={<RoleRoute allowedRoles={['ADMIN']} />}>
                <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
                <Route path="/admin/users" element={<AdminUsersPage />} />
                <Route path="/admin/courses" element={<AdminCoursesPage />} />
                <Route path="/admin/enrollments" element={<AdminEnrollmentsPage />} />
                <Route path="/admin/certificates" element={<AdminCertificatesPage />} />
                <Route path="/admin/analytics" element={<AdminAnalyticsPage />} />
              </Route>
            </Route>

            <Route path="*" element={<FallbackRedirect />} />
          </Routes>
        </Suspense>
      </BrowserRouter>
    </AuthProvider>
  );
}
