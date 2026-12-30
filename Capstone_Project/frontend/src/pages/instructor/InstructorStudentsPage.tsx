import { useEffect, useState } from 'react';
import { courseApi } from '../../api/courseApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { Course } from '../../types/course';
import type { CourseEnrollmentStats, CourseStudent, EnrollmentStatus } from '../../types/enrollment';

export function InstructorStudentsPage() {
  const [courses, setCourses] = useState<Course[]>([]);
  const [selectedCourseId, setSelectedCourseId] = useState('');
  const [students, setStudents] = useState<CourseStudent[]>([]);
  const [stats, setStats] = useState<CourseEnrollmentStats | null>(null);
  const [status, setStatus] = useState<EnrollmentStatus | ''>('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      try {
        const res = await courseApi.listInstructorCourses({ page: 0, size: 50 });
        setCourses(res.content);
        if (res.content.length > 0) setSelectedCourseId(res.content[0].id);
      } catch (err) {
        setError(extractApiError(err).message);
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  const loadRoster = async (courseId: string) => {
    if (!courseId) return;
    setLoading(true);
    setError(null);
    try {
      const [roster, st] = await Promise.all([
        enrollmentApi.getCourseStudents(courseId, { status, q: query, page, size: 20 }),
        enrollmentApi.getCourseStatistics(courseId),
      ]);
      setStudents(roster.content);
      setTotalPages(roster.totalPages);
      setStats(st);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (selectedCourseId) void loadRoster(selectedCourseId);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedCourseId, status, page]);

  return (
    <DashboardShell title="Enrolled Students">
      <div className="space-y-6">
        <div className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <select
            value={selectedCourseId}
            onChange={(e) => {
              setSelectedCourseId(e.target.value);
              setPage(0);
            }}
            className="min-w-64 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          >
            {courses.length === 0 && <option value="">No courses created yet</option>}
            {courses.map((c) => (
              <option key={c.id} value={c.id}>
                {c.title} ({c.status})
              </option>
            ))}
          </select>
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search student name..."
            className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as EnrollmentStatus | '');
              setPage(0);
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
          >
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          <button
            type="button"
            onClick={() => {
              setPage(0);
              void loadRoster(selectedCourseId);
            }}
            className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            Apply
          </button>
        </div>

        {stats && (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {[
              { label: 'Total Enrolled', value: stats.totalEnrollments },
              { label: 'Active', value: stats.activeEnrollments },
              { label: 'Avg Progress', value: `${Number(stats.averageProgressPercentage).toFixed(1)}%` },
              { label: 'Avg Rating', value: `${Number(stats.averageRating).toFixed(2)} (${stats.ratingCount})` },
            ].map((card) => (
              <div key={card.label} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                <p className="text-xs font-medium text-slate-500">{card.label}</p>
                <p className="mt-1 text-2xl font-bold tabular-nums text-slate-900">{card.value}</p>
              </div>
            ))}
          </div>
        )}

        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Student</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Progress</th>
                <th className="px-4 py-3">Enrolled</th>
                <th className="px-4 py-3">Last Accessed</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={5} className="px-4 py-10 text-center text-slate-500">Loading students...</td>
                </tr>
              ) : students.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-4 py-10 text-center text-slate-500">
                    No enrollments found for this course.
                  </td>
                </tr>
              ) : (
                students.map((s) => (
                  <tr key={s.enrollmentId}>
                    <td className="px-4 py-3 font-medium text-slate-900">{s.studentName}</td>
                    <td className="px-4 py-3">{s.status}</td>
                    <td className="px-4 py-3 tabular-nums">{Number(s.progressPercentage).toFixed(0)}%</td>
                    <td className="px-4 py-3 text-slate-500">{new Date(s.enrolledAt).toLocaleDateString()}</td>
                    <td className="px-4 py-3 text-slate-500">
                      {s.lastAccessedAt ? new Date(s.lastAccessedAt).toLocaleDateString() : 'Not started'}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="flex justify-end gap-2">
            <button disabled={page <= 0} onClick={() => setPage((p) => p - 1)} className="rounded-lg border px-3 py-1.5 text-sm disabled:opacity-40">Previous</button>
            <button disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)} className="rounded-lg border px-3 py-1.5 text-sm disabled:opacity-40">Next</button>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
