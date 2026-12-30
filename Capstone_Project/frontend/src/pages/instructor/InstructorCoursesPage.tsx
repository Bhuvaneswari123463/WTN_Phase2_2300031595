import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { courseApi } from '../../api/courseApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import { useAuth } from '../../context/AuthContext';
import type { Course, CoursePage, CourseStatus } from '../../types/course';

export function InstructorCoursesPage() {
  const { user } = useAuth();
  const [data, setData] = useState<CoursePage | null>(null);
  const [status, setStatus] = useState<CourseStatus | ''>('');
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [confirmAction, setConfirmAction] = useState<{ type: 'delete' | 'archive'; course: Course } | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await courseApi.listInstructorCourses({ status, q, page, size: 10 }));
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [status, q, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const executeConfirmed = async () => {
    if (!confirmAction) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      if (confirmAction.type === 'delete') {
        await courseApi.deleteDraftCourse(confirmAction.course.id);
        setNotice(`Draft "${confirmAction.course.title}" deleted.`);
      } else {
        await courseApi.archiveCourse(confirmAction.course.id);
        setNotice(`"${confirmAction.course.title}" archived.`);
      }
      setConfirmAction(null);
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <DashboardShell title="My Courses">
      <div className="space-y-4">
        {!user?.instructorApproved && (
          <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            Administrator approval is required before you can create or publish courses.
          </div>
        )}
        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}
        {notice && (
          <div role="status" className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">
            {notice}
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
          <div className="flex flex-wrap items-center gap-3">
            <input
              type="search"
              value={q}
              onChange={(e) => {
                setPage(0);
                setQ(e.target.value);
              }}
              placeholder="Search my courses..."
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600"
            />
            <select
              value={status}
              onChange={(e) => {
                setPage(0);
                setStatus(e.target.value as CourseStatus | '');
              }}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All statuses</option>
              <option value="DRAFT">Draft</option>
              <option value="PUBLISHED">Published</option>
              <option value="ARCHIVED">Archived</option>
            </select>
          </div>
          <Link
            to="/instructor/courses/new"
            className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            + Create Course
          </Link>
        </div>

        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-600">
                <tr>
                  <th className="px-4 py-3">Course</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Level</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Sections</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                      Loading courses...
                    </td>
                  </tr>
                ) : !data || data.content.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                      No courses yet. Click &ldquo;Create Course&rdquo; to start authoring.
                    </td>
                  </tr>
                ) : (
                  data.content.map((c) => (
                    <tr key={c.id} className="hover:bg-slate-50/70">
                      <td className="px-4 py-3">
                        <Link to={`/courses/${c.slug}`} className="font-semibold text-slate-900 hover:text-indigo-700">
                          {c.title}
                        </Link>
                        <p className="text-xs text-slate-500">{c.slug}</p>
                      </td>
                      <td className="px-4 py-3 text-slate-700">{c.category.name}</td>
                      <td className="px-4 py-3 text-slate-600">{c.difficulty}</td>
                      <td className="px-4 py-3">
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                            c.status === 'PUBLISHED'
                              ? 'bg-teal-50 text-teal-700'
                              : c.status === 'ARCHIVED'
                                ? 'bg-slate-100 text-slate-600'
                                : 'bg-amber-50 text-amber-800'
                          }`}
                        >
                          {c.status}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-slate-600">{c.sectionCount}</td>
                      <td className="px-4 py-3 text-right">
                        <div className="flex justify-end gap-2">
                          <Link
                            to={`/instructor/courses/${c.id}/edit`}
                            className="rounded-md border border-indigo-200 bg-indigo-50 px-2.5 py-1 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                          >
                            Edit
                          </Link>
                          {c.status === 'DRAFT' && (
                            <button
                              type="button"
                              onClick={() => setConfirmAction({ type: 'delete', course: c })}
                              className="rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-100"
                            >
                              Delete
                            </button>
                          )}
                          {c.status !== 'ARCHIVED' && (
                            <button
                              type="button"
                              onClick={() => setConfirmAction({ type: 'archive', course: c })}
                              className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                            >
                              Archive
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          {data && data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-xs text-slate-600">
              <span>
                Page {data.page + 1} of {data.totalPages}
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={data.first}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={data.last}
                  onClick={() => setPage((p) => p + 1)}
                  className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      {confirmAction && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h2 className="text-lg font-bold text-slate-900">
              {confirmAction.type === 'delete' ? 'Delete draft course?' : 'Archive course?'}
            </h2>
            <p className="mt-2 text-sm text-slate-600">
              {confirmAction.type === 'delete'
                ? `This permanently deletes "${confirmAction.course.title}" and its curriculum sections.`
                : `Archiving hides "${confirmAction.course.title}" from the public catalog.`}
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmAction(null)}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={busy}
                onClick={() => void executeConfirmed()}
                className={`rounded-lg px-4 py-2 text-sm font-semibold text-white disabled:opacity-60 ${
                  confirmAction.type === 'delete' ? 'bg-rose-600 hover:bg-rose-700' : 'bg-slate-800 hover:bg-slate-900'
                }`}
              >
                {busy ? 'Processing...' : confirmAction.type === 'delete' ? 'Delete draft' : 'Archive course'}
              </button>
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
