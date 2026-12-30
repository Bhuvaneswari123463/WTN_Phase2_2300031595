import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, BookOpen, CheckCircle2, ClipboardList, PlusCircle, Users } from 'lucide-react';
import { assessmentApi } from '../../api/assessmentApi';
import { courseApi } from '../../api/courseApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { DashboardShell } from '../../components/DashboardShell';
import { EmptyState, StatCard, StatusBadge } from '../../components/ui/Primitives';
import { useAuth } from '../../context/AuthContext';
import type { Course } from '../../types/course';

export function InstructorDashboardPage() {
  const { user } = useAuth();
  const [courses, setCourses] = useState<Course[]>([]);
  const [activeStudents, setActiveStudents] = useState(0);
  const [pendingGrading, setPendingGrading] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      try {
        const [cRes, enrStats, asStats] = await Promise.all([
          courseApi.listInstructorCourses({ page: 0, size: 10 }),
          enrollmentApi.getInstructorStatistics().catch(() => ({ totalEnrollments: 0, activeEnrollments: 0 })),
          assessmentApi.getInstructorStats().catch(() => ({ pendingGradingCount: 0, publishedAssignments: 0, publishedQuizzes: 0 })),
        ]);
        setCourses(cRes.content);
        setActiveStudents(enrStats.totalEnrollments ?? 0);
        setPendingGrading(asStats.pendingGradingCount ?? 0);
      } catch {
        setCourses([]);
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, []);

  if (!user) return null;

  const publishedCount = courses.filter((c) => c.status === 'PUBLISHED').length;
  const draftCount = courses.filter((c) => c.status === 'DRAFT').length;

  return (
    <DashboardShell title={`Instructor Studio — ${user.fullName}`}>
      <div className="space-y-6">
        {!user.instructorApproved ? (
          <div className="flex items-start gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
            <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
            <div>
              <p className="font-semibold">Administrator approval required before publishing courses</p>
              <p className="mt-0.5 text-xs text-amber-800">
                You may prepare drafts while an administrator reviews your instructor application.
              </p>
            </div>
          </div>
        ) : (
          <div className="flex items-center gap-3 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900">
            <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
            <span className="font-medium">Approved instructor — ready to create and publish courses.</span>
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Total Courses" value={courses.length} sublabel={`${draftCount} draft(s)`} icon={<BookOpen className="h-5 w-5" />} tone="indigo" />
          <StatCard label="Published" value={publishedCount} icon={<CheckCircle2 className="h-5 w-5" />} tone="emerald" />
          <StatCard label="Total Enrollments" value={activeStudents} icon={<Users className="h-5 w-5" />} tone="slate" />
          <StatCard label="Pending Grading" value={pendingGrading} icon={<ClipboardList className="h-5 w-5" />} tone={pendingGrading > 0 ? 'amber' : 'emerald'} />
        </div>

        <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Your Courses</h2>
              <p className="text-xs text-slate-500">Manage curriculum, lessons, assignments, quizzes, and grading.</p>
            </div>
            <Link
              to="/instructor/courses/new"
              className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
            >
              <PlusCircle className="h-4 w-4" />
              Create Course
            </Link>
          </div>

          {loading ? (
            <p className="py-8 text-center text-sm text-slate-500">Loading your courses...</p>
          ) : courses.length === 0 ? (
            <div className="mt-4">
              <EmptyState
                title="No courses created yet"
                description="Create your first course to build curriculum sections, upload videos and PDFs, and author assessments."
              />
            </div>
          ) : (
            <div className="mt-5 overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Course</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Rating</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {courses.map((c) => (
                    <tr key={c.id} className="hover:bg-slate-50">
                      <td className="px-4 py-3 font-semibold text-slate-900">{c.title}</td>
                      <td className="px-4 py-3"><StatusBadge status={c.status} /></td>
                      <td className="px-4 py-3 text-xs text-slate-600">
                        {c.ratingCount > 0 ? `${Number(c.averageRating).toFixed(1)} (${c.ratingCount})` : 'No ratings yet'}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <Link
                          to={`/instructor/courses/${c.id}/edit`}
                          className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-50"
                        >
                          Manage
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </DashboardShell>
  );
}
