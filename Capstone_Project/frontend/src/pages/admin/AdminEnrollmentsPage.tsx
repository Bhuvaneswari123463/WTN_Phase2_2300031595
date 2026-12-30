import { useEffect, useState } from 'react';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { AdminEnrollmentStats, Enrollment, EnrollmentStatus } from '../../types/enrollment';

export function AdminEnrollmentsPage() {
  const [stats, setStats] = useState<AdminEnrollmentStats | null>(null);
  const [items, setItems] = useState<Enrollment[]>([]);
  const [selected, setSelected] = useState<Enrollment | null>(null);
  const [status, setStatus] = useState<EnrollmentStatus | ''>('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [st, list] = await Promise.all([
        enrollmentApi.getAdminStatistics(),
        enrollmentApi.getAdminEnrollments({ status, q: query, page, size: 20 }),
      ]);
      setStats(st);
      setItems(list.content);
      setTotalPages(list.totalPages);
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

  return (
    <DashboardShell title="Enrollment Management">
      <div className="space-y-6">
        {stats && (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {[
              { label: 'Total Enrollments', value: stats.totalEnrollments },
              { label: 'Active', value: stats.activeEnrollments },
              { label: 'Completed', value: stats.completedEnrollments },
              { label: 'Cancelled', value: stats.cancelledEnrollments },
            ].map((c) => (
              <div key={c.label} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                <p className="text-xs font-medium text-slate-500">{c.label}</p>
                <p className="mt-1 text-2xl font-bold tabular-nums text-slate-900">{c.value}</p>
              </div>
            ))}
          </div>
        )}

        <form
          onSubmit={(e) => {
            e.preventDefault();
            setPage(0);
            void load();
          }}
          className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
        >
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by student, course, or instructor..."
            className="min-w-64 flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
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
          <button type="submit" className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
            Search
          </button>
        </form>

        {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Student</th>
                <th className="px-4 py-3">Course</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Progress</th>
                <th className="px-4 py-3">Enrolled</th>
                <th className="px-4 py-3">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={6} className="px-4 py-10 text-center text-slate-500">Loading enrollments...</td></tr>
              ) : items.length === 0 ? (
                <tr><td colSpan={6} className="px-4 py-10 text-center text-slate-500">No enrollments found.</td></tr>
              ) : (
                items.map((e) => (
                  <tr key={e.id}>
                    <td className="px-4 py-3 font-medium text-slate-900">{e.studentName}</td>
                    <td className="px-4 py-3 text-slate-700">{e.courseTitle}</td>
                    <td className="px-4 py-3">{e.status}</td>
                    <td className="px-4 py-3 tabular-nums">{Number(e.progressPercentage).toFixed(0)}%</td>
                    <td className="px-4 py-3 text-slate-500">{new Date(e.enrolledAt).toLocaleDateString()}</td>
                    <td className="px-4 py-3">
                      <button type="button" onClick={() => setSelected(e)} className="text-xs font-semibold text-indigo-600 hover:underline">
                        View
                      </button>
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

        {selected && (
          <div className="fixed inset-0 z-20 flex items-center justify-center bg-slate-900/40 p-4">
            <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
              <div className="flex items-start justify-between">
                <h2 className="text-lg font-bold text-slate-900">Enrollment Details</h2>
                <button type="button" onClick={() => setSelected(null)} className="text-sm text-slate-500 hover:text-slate-900">Close</button>
              </div>
              <dl className="mt-4 space-y-2 text-sm">
                <div className="flex justify-between"><dt className="text-slate-500">ID</dt><dd className="font-mono text-xs">{selected.id}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Student</dt><dd>{selected.studentName}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Course</dt><dd>{selected.courseTitle}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Instructor</dt><dd>{selected.instructorName}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Status</dt><dd className="font-semibold">{selected.status}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Progress</dt><dd>{Number(selected.progressPercentage).toFixed(2)}%</dd></div>
                <div className="flex justify-between"><dt className="text-slate-500">Enrolled At</dt><dd>{new Date(selected.enrolledAt).toLocaleString()}</dd></div>
              </dl>
            </div>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
