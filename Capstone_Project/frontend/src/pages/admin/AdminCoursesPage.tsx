import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { courseApi } from '../../api/courseApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { Category, Course, CourseDifficulty, CoursePage, CourseStatus } from '../../types/course';

export function AdminCoursesPage() {
  const [courses, setCourses] = useState<CoursePage | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [status, setStatus] = useState<CourseStatus | ''>('');
  const [difficulty, setDifficulty] = useState<CourseDifficulty | ''>('');
  const [categoryId, setCategoryId] = useState('');
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // Category form
  const [catName, setCatName] = useState('');
  const [catDesc, setCatDesc] = useState('');
  const [editingCat, setEditingCat] = useState<Category | null>(null);

  // Moderation modal
  const [modTarget, setModTarget] = useState<Course | null>(null);
  const [modStatus, setModStatus] = useState<CourseStatus>('PUBLISHED');
  const [modNote, setModNote] = useState('');
  const [busy, setBusy] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [pageData, catList] = await Promise.all([
        courseApi.listAdminCourses({ status, categoryId, difficulty, q, page, size: 12 }),
        courseApi.listCategories(true),
      ]);
      setCourses(pageData);
      setCategories(catList);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [status, categoryId, difficulty, q, page]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const handleSaveCategory = async (e: FormEvent) => {
    e.preventDefault();
    if (!catName.trim()) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      if (editingCat) {
        await courseApi.updateCategory(editingCat.id, {
          name: catName.trim(),
          description: catDesc.trim() || undefined,
          active: editingCat.active,
        });
        setNotice(`Category "${catName.trim()}" updated.`);
      } else {
        await courseApi.createCategory({ name: catName.trim(), description: catDesc.trim() || undefined });
        setNotice(`Category "${catName.trim()}" created.`);
      }
      setCatName('');
      setCatDesc('');
      setEditingCat(null);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusy(false);
    }
  };

  const handleToggleCategory = async (cat: Category) => {
    setBusy(true);
    setError(null);
    try {
      await courseApi.updateCategory(cat.id, {
        name: cat.name,
        slug: cat.slug,
        description: cat.description || undefined,
        active: !cat.active,
      });
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusy(false);
    }
  };

  const handleModerate = async () => {
    if (!modTarget) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await courseApi.moderateCourse(modTarget.id, modStatus, modNote);
      setNotice(`Course "${modTarget.title}" moved to ${modStatus}.`);
      setModTarget(null);
      setModNote('');
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <DashboardShell title="Administrator Course Management">
      <div className="space-y-6">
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

        <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-lg font-bold text-slate-900">Categories</h2>
          <form onSubmit={(e) => void handleSaveCategory(e)} className="mt-4 flex flex-wrap gap-3">
            <input
              type="text"
              required
              value={catName}
              onChange={(e) => setCatName(e.target.value)}
              placeholder="Category name"
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <input
              type="text"
              value={catDesc}
              onChange={(e) => setCatDesc(e.target.value)}
              placeholder="Description (optional)"
              className="min-w-[220px] flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <button
              type="submit"
              disabled={busy}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              {editingCat ? 'Update category' : 'Add category'}
            </button>
            {editingCat && (
              <button
                type="button"
                onClick={() => {
                  setEditingCat(null);
                  setCatName('');
                  setCatDesc('');
                }}
                className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                Cancel
              </button>
            )}
          </form>

          <div className="mt-4 flex flex-wrap gap-2">
            {categories.map((c) => (
              <div
                key={c.id}
                className={`flex items-center gap-2 rounded-full border px-3 py-1 text-xs ${
                  c.active ? 'border-slate-200 bg-slate-50 text-slate-800' : 'border-rose-200 bg-rose-50 text-rose-700'
                }`}
              >
                <span className="font-semibold">{c.name}</span>
                <button
                  type="button"
                  onClick={() => {
                    setEditingCat(c);
                    setCatName(c.name);
                    setCatDesc(c.description || '');
                  }}
                  className="text-indigo-600 hover:underline"
                >
                  Edit
                </button>
                <button
                  type="button"
                  onClick={() => void handleToggleCategory(c)}
                  className="text-slate-600 hover:underline"
                >
                  {c.active ? 'Disable' : 'Enable'}
                </button>
              </div>
            ))}
          </div>
        </section>

        <section className="space-y-4">
          <div className="flex flex-wrap gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
            <input
              type="search"
              value={q}
              onChange={(e) => {
                setPage(0);
                setQ(e.target.value);
              }}
              placeholder="Search courses or instructors..."
              className="min-w-[220px] flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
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
            <select
              value={categoryId}
              onChange={(e) => {
                setPage(0);
                setCategoryId(e.target.value);
              }}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <select
              value={difficulty}
              onChange={(e) => {
                setPage(0);
                setDifficulty(e.target.value as CourseDifficulty | '');
              }}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All levels</option>
              <option value="BEGINNER">Beginner</option>
              <option value="INTERMEDIATE">Intermediate</option>
              <option value="ADVANCED">Advanced</option>
            </select>
          </div>

          <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-600">
                  <tr>
                    <th className="px-4 py-3">Course</th>
                    <th className="px-4 py-3">Instructor</th>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {loading ? (
                    <tr>
                      <td colSpan={5} className="px-4 py-10 text-center text-slate-500">
                        Loading courses...
                      </td>
                    </tr>
                  ) : !courses || courses.content.length === 0 ? (
                    <tr>
                      <td colSpan={5} className="px-4 py-10 text-center text-slate-500">
                        No courses match the current filter.
                      </td>
                    </tr>
                  ) : (
                    courses.content.map((c) => (
                      <tr key={c.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3">
                          <Link to={`/courses/${c.slug}`} className="font-semibold text-slate-900 hover:text-indigo-700">
                            {c.title}
                          </Link>
                          <p className="text-xs text-slate-500">{c.difficulty} · {c.sectionCount} sections</p>
                        </td>
                        <td className="px-4 py-3 text-slate-700">{c.instructorName}</td>
                        <td className="px-4 py-3 text-slate-600">{c.category.name}</td>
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
                        <td className="px-4 py-3 text-right">
                          <button
                            type="button"
                            onClick={() => {
                              setModTarget(c);
                              setModStatus(c.status);
                              setModNote(c.moderationNote || '');
                            }}
                            className="rounded-md border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                          >
                            Moderate
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </div>

      {modTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h2 className="text-lg font-bold text-slate-900">Moderate course</h2>
            <p className="mt-1 text-sm text-slate-600">{modTarget.title}</p>
            <label className="mt-4 block text-sm font-medium text-slate-700">New status</label>
            <select
              value={modStatus}
              onChange={(e) => setModStatus(e.target.value as CourseStatus)}
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="DRAFT">Draft</option>
              <option value="PUBLISHED">Published</option>
              <option value="ARCHIVED">Archived</option>
            </select>
            <label className="mt-4 block text-sm font-medium text-slate-700">Moderation note</label>
            <textarea
              rows={3}
              value={modNote}
              onChange={(e) => setModNote(e.target.value)}
              placeholder="Audit note recorded in publication history..."
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setModTarget(null)}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={busy}
                onClick={() => void handleModerate()}
                className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
              >
                Save decision
              </button>
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
