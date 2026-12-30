import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { Enrollment, EnrollmentStatus } from '../../types/enrollment';

export function MyLearningPage() {
  const [items, setItems] = useState<Enrollment[]>([]);
  const [status, setStatus] = useState<EnrollmentStatus | ''>('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [cancellingId, setCancellingId] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await enrollmentApi.getMyCourses({ status, q: query, page, size: 12 });
      setItems(res.content);
      setTotalPages(res.totalPages);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [status, page]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    void load();
  };

  const handleCancel = async (enrollment: Enrollment) => {
    if (!window.confirm(`Cancel enrollment in "${enrollment.courseTitle}"?`)) return;
    setCancellingId(enrollment.id);
    setError(null);
    try {
      await enrollmentApi.cancelEnrollment(enrollment.id, 'Cancelled from My Learning');
      setNotice(`Enrollment in "${enrollment.courseTitle}" has been cancelled.`);
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setCancellingId(null);
    }
  };

  return (
    <DashboardShell title="My Learning">
      <div className="space-y-6">
        <form onSubmit={handleSearch} className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search enrolled courses or instructors..."
            className="min-w-60 flex-1 rounded-lg border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
          />
          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as EnrollmentStatus | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600"
          >
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          <button
            type="submit"
            className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            Filter
          </button>
        </form>

        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}
        {notice && (
          <div className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">
            {notice}
          </div>
        )}

        {loading ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
            Loading your enrollments...
          </div>
        ) : items.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center">
            <p className="text-base font-semibold text-slate-900">No enrolled courses yet</p>
            <p className="mt-1 text-sm text-slate-500">Browse published courses to start learning for free.</p>
            <Link
              to="/courses"
              className="mt-4 inline-flex rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
            >
              Explore catalog
            </Link>
          </div>
        ) : (
          <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
            {items.map((item) => (
              <article key={item.id} className="flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
                {item.courseThumbnailUrl ? (
                  <img
                    src={item.courseThumbnailUrl}
                    alt={item.courseTitle}
                    className="h-36 w-full object-cover"
                  />
                ) : (
                  <div className="flex h-36 items-center justify-center bg-gradient-to-br from-indigo-50 to-slate-100 text-sm font-semibold text-indigo-700">
                    LearnSphere Course
                  </div>
                )}
                <div className="flex flex-1 flex-col p-5">
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        item.status === 'ACTIVE'
                          ? 'bg-teal-50 text-teal-700'
                          : item.status === 'COMPLETED'
                            ? 'bg-indigo-50 text-indigo-700'
                            : 'bg-slate-100 text-slate-600'
                      }`}
                    >
                      {item.status}
                    </span>
                    <span className="text-xs text-slate-500">
                      {new Date(item.enrolledAt).toLocaleDateString()}
                    </span>
                  </div>
                  <h2 className="mt-3 text-base font-bold text-slate-900">
                    <Link to={`/courses/${item.courseSlug || item.courseId}`} className="hover:text-indigo-600">
                      {item.courseTitle}
                    </Link>
                  </h2>
                  <p className="mt-1 text-xs text-slate-500">Instructor: {item.instructorName}</p>

                  <div className="mt-4">
                    <div className="flex justify-between text-xs text-slate-600">
                      <span>Overall Progress</span>
                      <span className="font-semibold tabular-nums">{Number(item.progressPercentage).toFixed(0)}%</span>
                    </div>
                    <div className="mt-1 h-2 w-full overflow-hidden rounded-full bg-slate-100">
                      <div
                        className={`h-full rounded-full ${item.status === 'COMPLETED' ? 'bg-indigo-600' : 'bg-teal-600'}`}
                        style={{ width: `${Math.min(100, Math.max(0, Number(item.progressPercentage)))}%` }}
                      />
                    </div>
                    <p className="mt-1.5 text-[11px] text-slate-500">
                      Lessons {item.completedLessonsCount}/{item.totalLessonsSnapshot} · Assignments {item.completedAssignmentsCount ?? 0}/{item.totalAssignmentsSnapshot ?? 0} · Quizzes {item.completedQuizzesCount ?? 0}/{item.totalQuizzesSnapshot ?? 0}
                    </p>
                  </div>

                  <div className="mt-5 flex flex-wrap gap-2 pt-2">
                    {item.status !== 'CANCELLED' && (
                      <>
                        <Link
                          to={`/learn/${item.courseId}`}
                          className="flex-1 rounded-lg bg-indigo-600 px-3 py-2 text-center text-xs font-semibold text-white hover:bg-indigo-700"
                        >
                          {item.status === 'COMPLETED' ? 'Review Course' : 'Continue Learning'}
                        </Link>
                        <Link
                          to={`/learn/${item.courseId}/assessments`}
                          className="rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                        >
                          Assessments
                        </Link>
                        {item.status === 'COMPLETED' && (
                          <Link
                            to="/student/certificates"
                            className="rounded-lg border border-teal-200 bg-teal-50 px-3 py-2 text-xs font-semibold text-teal-800 hover:bg-teal-100"
                          >
                            Certificate
                          </Link>
                        )}
                      </>
                    )}
                    {item.canCancel && (
                      <button
                        type="button"
                        disabled={cancellingId === item.id}
                        onClick={() => void handleCancel(item)}
                        className="rounded-lg border border-rose-200 px-3 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-50 disabled:opacity-50"
                      >
                        {cancellingId === item.id ? 'Cancelling...' : 'Cancel'}
                      </button>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        )}

        {totalPages > 1 && (
          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm disabled:opacity-40"
            >
              Previous
            </button>
            <span className="text-xs text-slate-600">
              Page {page + 1} of {totalPages}
            </span>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm disabled:opacity-40"
            >
              Next
            </button>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
