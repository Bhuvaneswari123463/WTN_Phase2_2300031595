import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Search } from 'lucide-react';
import { courseApi } from '../../api/courseApi';
import { extractApiError } from '../../api/httpClient';
import { CourseCard } from '../../components/CourseCard';
import { PublicNavbar } from '../../components/PublicNavbar';
import { SiteFooter } from '../../components/SiteFooter';
import { EmptyState, ErrorState, SkeletonCard } from '../../components/ui/Primitives';
import type { Category, CourseDifficulty, CoursePage } from '../../types/course';

export function CourseCatalogPage() {
  const [params, setParams] = useSearchParams();
  const [categories, setCategories] = useState<Category[]>([]);
  const [catalog, setCatalog] = useState<CoursePage | null>(null);
  const [q, setQ] = useState(params.get('q') || '');
  const [debouncedQ, setDebouncedQ] = useState(q);
  const [categoryId, setCategoryId] = useState(params.get('categoryId') || '');
  const [difficulty, setDifficulty] = useState<CourseDifficulty | ''>(
    (params.get('difficulty') as CourseDifficulty) || ''
  );
  const [sort, setSort] = useState('publishedAt,desc');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    void courseApi.listCategories().then(setCategories).catch(() => {});
  }, []);

  useEffect(() => {
    const t = window.setTimeout(() => setDebouncedQ(q), 300);
    return () => window.clearTimeout(t);
  }, [q]);

  const loadCatalog = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await courseApi.searchCatalog({
        q: debouncedQ,
        categoryId,
        difficulty,
        sort,
        page,
        size: 9,
      });
      setCatalog(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [debouncedQ, categoryId, difficulty, sort, page]);

  useEffect(() => {
    void loadCatalog();
    const next = new URLSearchParams();
    if (debouncedQ) next.set('q', debouncedQ);
    if (categoryId) next.set('categoryId', categoryId);
    if (difficulty) next.set('difficulty', difficulty);
    setParams(next, { replace: true });
  }, [loadCatalog, debouncedQ, categoryId, difficulty, setParams]);

  return (
    <div className="flex min-h-screen flex-col bg-slate-50">
      <PublicNavbar />

      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-10 sm:px-6 lg:px-8">
        <div className="mb-8">
          <h1 className="text-3xl font-extrabold tracking-tight text-slate-900">Course Catalog</h1>
          <p className="mt-1.5 text-sm text-slate-600">
            Explore published courses authored by approved LearnSphere instructors.
          </p>
        </div>

        <div className="mb-7 flex flex-wrap items-center gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <div className="relative min-w-[220px] flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" aria-hidden="true" />
            <input
              type="search"
              value={q}
              onChange={(e) => {
                setPage(0);
                setQ(e.target.value);
              }}
              placeholder="Search courses or instructors..."
              aria-label="Search courses"
              className="w-full rounded-lg border border-slate-300 py-2 pr-3 pl-9 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            />
          </div>
          <select
            value={categoryId}
            aria-label="Filter by category"
            onChange={(e) => {
              setPage(0);
              setCategoryId(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-indigo-600"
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
            aria-label="Filter by difficulty"
            onChange={(e) => {
              setPage(0);
              setDifficulty(e.target.value as CourseDifficulty | '');
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-indigo-600"
          >
            <option value="">All levels</option>
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
          </select>
          <select
            value={sort}
            aria-label="Sort courses"
            onChange={(e) => {
              setPage(0);
              setSort(e.target.value);
            }}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-indigo-600"
          >
            <option value="publishedAt,desc">Newest</option>
            <option value="title,asc">Title (A–Z)</option>
            <option value="estimatedDurationMinutes,asc">Shortest first</option>
            <option value="estimatedDurationMinutes,desc">Longest first</option>
          </select>
        </div>

        {error && <div className="mb-6"><ErrorState message={error} onRetry={() => void loadCatalog()} /></div>}

        {loading ? (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3, 4, 5, 6].map((i) => <SkeletonCard key={i} />)}
          </div>
        ) : !catalog || catalog.content.length === 0 ? (
          <EmptyState
            title="No published courses found"
            description="Try adjusting your search keywords or clearing your category and level filters."
            action={
              (q || categoryId || difficulty) && (
                <button
                  type="button"
                  onClick={() => {
                    setQ('');
                    setCategoryId('');
                    setDifficulty('');
                    setPage(0);
                  }}
                  className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Clear filters
                </button>
              )
            }
          />
        ) : (
          <>
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {catalog.content.map((course) => (
                <CourseCard key={course.id} course={course} />
              ))}
            </div>

            {catalog.totalPages > 1 && (
              <div className="mt-8 flex flex-wrap items-center justify-between gap-3 text-sm text-slate-600">
                <span>
                  Page {catalog.page + 1} of {catalog.totalPages} ({catalog.totalElements} courses)
                </span>
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={catalog.first}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="rounded-lg border border-slate-300 bg-white px-3.5 py-1.5 font-medium disabled:opacity-40"
                  >
                    Previous
                  </button>
                  <button
                    type="button"
                    disabled={catalog.last}
                    onClick={() => setPage((p) => p + 1)}
                    className="rounded-lg border border-slate-300 bg-white px-3.5 py-1.5 font-medium disabled:opacity-40"
                  >
                    Next
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </main>

      <SiteFooter />
    </div>
  );
}
