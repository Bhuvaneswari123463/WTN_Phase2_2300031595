import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, BookOpen, CheckCircle2, Clock, Compass } from 'lucide-react';
import { certificateApi } from '../../api/certificateApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { DashboardShell } from '../../components/DashboardShell';
import { EmptyState, ProgressBar, SkeletonCard, StatCard, StatusBadge } from '../../components/ui/Primitives';
import { useAuth } from '../../context/AuthContext';
import type { Enrollment } from '../../types/enrollment';

export function StudentDashboardPage() {
  const { user } = useAuth();
  const [enrollments, setEnrollments] = useState<Enrollment[]>([]);
  const [certCount, setCertCount] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      try {
        const [enrRes, certRes] = await Promise.all([
          enrollmentApi.getMyCourses({ page: 0, size: 20 }),
          certificateApi.myCertificates(0, 1),
        ]);
        setEnrollments(enrRes.content);
        setCertCount(certRes.totalElements);
      } catch {
        setEnrollments([]);
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, []);

  if (!user) return null;

  const activeCount = enrollments.filter((e) => e.status === 'ACTIVE').length;
  const completedCount = enrollments.filter((e) => e.status === 'COMPLETED').length;
  const avgProgress =
    enrollments.length === 0
      ? 0
      : Math.round(
          enrollments
            .filter((e) => e.status !== 'CANCELLED')
            .reduce((sum, e) => sum + Number(e.progressPercentage || 0), 0) /
            Math.max(1, enrollments.filter((e) => e.status !== 'CANCELLED').length)
        );
  const recent = enrollments.filter((e) => e.status !== 'CANCELLED').slice(0, 3);

  return (
    <DashboardShell title={`Welcome back, ${user.fullName}`}>
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Enrolled Courses" value={enrollments.length} icon={<BookOpen className="h-5 w-5" />} tone="indigo" />
          <StatCard label="Active Learning" value={activeCount} sublabel={`Avg progress: ${avgProgress}%`} icon={<Clock className="h-5 w-5" />} tone="amber" />
          <StatCard label="Completed Courses" value={completedCount} icon={<CheckCircle2 className="h-5 w-5" />} tone="emerald" />
          <StatCard label="Earned Certificates" value={certCount} icon={<Award className="h-5 w-5" />} tone="slate" />
        </div>

        <section className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-lg font-bold text-slate-900">Continue Learning</h2>
            <Link to="/student/my-learning" className="text-sm font-semibold text-indigo-600 hover:underline">
              View all enrollments →
            </Link>
          </div>

          {loading ? (
            <div className="grid gap-5 md:grid-cols-3">
              {[1, 2, 3].map((i) => <SkeletonCard key={i} />)}
            </div>
          ) : recent.length === 0 ? (
            <EmptyState
              icon={<Compass className="h-6 w-6" />}
              title="Start your first course"
              description="Browse published LearnSphere courses to enroll for free, complete lessons and assessments, and earn verified certificates."
              action={
                <Link to="/courses" className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
                  Browse Catalog
                </Link>
              }
            />
          ) : (
            <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
              {recent.map((e) => (
                <article key={e.id} className="flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
                  {e.courseThumbnailUrl ? (
                    <img src={e.courseThumbnailUrl} alt={e.courseTitle} className="h-32 w-full object-cover" />
                  ) : (
                    <div className="flex h-32 items-center justify-center bg-indigo-50 text-indigo-600">
                      <BookOpen className="h-8 w-8" />
                    </div>
                  )}
                  <div className="flex flex-1 flex-col p-5">
                    <div className="flex items-center justify-between gap-2">
                      <StatusBadge status={e.status} />
                      <span className="text-xs font-semibold tabular-nums text-slate-600">
                        {Number(e.progressPercentage).toFixed(0)}%
                      </span>
                    </div>
                    <h3 className="mt-2.5 line-clamp-1 font-bold text-slate-900">{e.courseTitle}</h3>
                    <p className="text-xs text-slate-500">{e.instructorName}</p>
                    <div className="mt-3">
                      <ProgressBar value={Number(e.progressPercentage)} tone={e.status === 'COMPLETED' ? 'indigo' : 'emerald'} />
                    </div>
                    <div className="mt-4 flex gap-2">
                      <Link
                        to={`/learn/${e.courseId}`}
                        className="flex-1 rounded-lg bg-indigo-600 px-3 py-2 text-center text-xs font-semibold text-white hover:bg-indigo-700"
                      >
                        {e.status === 'COMPLETED' ? 'Review' : 'Continue'}
                      </Link>
                      <Link
                        to={`/learn/${e.courseId}/assessments`}
                        className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                      >
                        Assessments
                      </Link>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </DashboardShell>
  );
}
