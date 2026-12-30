import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { courseApi } from '../../api/courseApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import { CourseLessonsPanel } from './CourseLessonsPanel';
import { CourseAssessmentsPanel } from './CourseAssessmentsPanel';
import type {
  Category,
  Course,
  CourseDifficulty,
  CourseSection,
  PublicationHistoryItem,
  PublicationReadiness,
} from '../../types/course';

export function CourseEditorPage() {
  const { courseId } = useParams<{ courseId: string }>();
  const isEditing = Boolean(courseId);
  const navigate = useNavigate();

  const [categories, setCategories] = useState<Category[]>([]);
  const [course, setCourse] = useState<Course | null>(null);
  const [readiness, setReadiness] = useState<PublicationReadiness | null>(null);
  const [history, setHistory] = useState<PublicationHistoryItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  // Wizard step for creation
  const [step, setStep] = useState(1);

  // Course form fields
  const [title, setTitle] = useState('');
  const [slug, setSlug] = useState('');
  const [description, setDescription] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [difficulty, setDifficulty] = useState<CourseDifficulty>('BEGINNER');
  const [language, setLanguage] = useState('English');
  const [thumbnailUrl, setThumbnailUrl] = useState('');
  const [estimatedDurationMinutes, setEstimatedDurationMinutes] = useState('60');
  const [outcomesText, setOutcomesText] = useState('');
  const [prerequisitesText, setPrerequisitesText] = useState('');

  // Section builder fields
  const [sections, setSections] = useState<CourseSection[]>([]);
  const [newSectionTitle, setNewSectionTitle] = useState('');
  const [newSectionDesc, setNewSectionDesc] = useState('');
  const [newSectionMinutes, setNewSectionMinutes] = useState('30');
  const [editingSectionId, setEditingSectionId] = useState<string | null>(null);
  const [sectionBusy, setSectionBusy] = useState(false);

  const loadCourseBundle = useCallback(async (id: string) => {
    const [detail, ready, hist] = await Promise.all([
      courseApi.getCourseDetail(id),
      courseApi.getReadiness(id),
      courseApi.getHistory(id),
    ]);
    setCourse(detail);
    setTitle(detail.title);
    setSlug(detail.slug);
    setDescription(detail.description);
    setCategoryId(detail.category.id);
    setDifficulty(detail.difficulty);
    setLanguage(detail.language);
    setThumbnailUrl(detail.thumbnailUrl || '');
    setEstimatedDurationMinutes(String(detail.estimatedDurationMinutes));
    setOutcomesText(detail.learningOutcomes.join('\n'));
    setPrerequisitesText(detail.prerequisites.join('\n'));
    setSections(detail.sections);
    setReadiness(ready);
    setHistory(hist);
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      setError(null);
      try {
        const cats = await courseApi.listCategories();
        if (!active) return;
        setCategories(cats);
        if (courseId) {
          await loadCourseBundle(courseId);
        } else if (cats.length > 0) {
          setCategoryId(cats[0].id);
        }
      } catch (err) {
        if (active) setError(extractApiError(err).message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [courseId, loadCourseBundle]);

  const toLines = (raw: string) =>
    raw
      .split('\n')
      .map((l) => l.trim())
      .filter(Boolean);

  const handleSaveCourse = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setFieldErrors({});
    setSaving(true);
    try {
      const payload = {
        title,
        slug: slug.trim() || undefined,
        description,
        categoryId,
        difficulty,
        language,
        thumbnailUrl: thumbnailUrl.trim() || undefined,
        estimatedDurationMinutes: Number(estimatedDurationMinutes) || 0,
        learningOutcomes: toLines(outcomesText),
        prerequisites: toLines(prerequisitesText),
      };
      if (isEditing && courseId) {
        await courseApi.updateCourse(courseId, payload);
        await loadCourseBundle(courseId);
        setNotice('Course details saved.');
      } else {
        const created = await courseApi.createCourse(payload);
        navigate(`/instructor/courses/${created.id}/edit`, { replace: true });
      }
    } catch (err) {
      const parsed = extractApiError(err);
      setError(parsed.message);
      setFieldErrors(parsed.fieldErrors);
    } finally {
      setSaving(false);
    }
  };

  const handleSaveSection = async (e: FormEvent) => {
    e.preventDefault();
    if (!courseId || !newSectionTitle.trim()) return;
    setSectionBusy(true);
    setError(null);
    setNotice(null);
    try {
      const payload = {
        title: newSectionTitle.trim(),
        description: newSectionDesc.trim() || undefined,
        estimatedDurationMinutes: Number(newSectionMinutes) || 0,
      };
      if (editingSectionId) {
        await courseApi.updateSection(courseId, editingSectionId, payload);
        setNotice('Section updated.');
      } else {
        await courseApi.addSection(courseId, payload);
        setNotice('Section added.');
      }
      setNewSectionTitle('');
      setNewSectionDesc('');
      setNewSectionMinutes('30');
      setEditingSectionId(null);
      await loadCourseBundle(courseId);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSectionBusy(false);
    }
  };

  const handleDeleteSection = async (sectionId: string) => {
    if (!courseId) return;
    setSectionBusy(true);
    setError(null);
    try {
      await courseApi.deleteSection(courseId, sectionId);
      await loadCourseBundle(courseId);
      setNotice('Section deleted.');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSectionBusy(false);
    }
  };

  const moveSection = async (index: number, delta: -1 | 1) => {
    if (!courseId) return;
    const target = index + delta;
    if (target < 0 || target >= sections.length) return;
    const copy = [...sections];
    const [item] = copy.splice(index, 1);
    copy.splice(target, 0, item);
    setSectionBusy(true);
    setError(null);
    try {
      await courseApi.reorderSections(courseId, copy.map((s) => s.id));
      await loadCourseBundle(courseId);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSectionBusy(false);
    }
  };

  const handlePublish = async () => {
    if (!courseId) return;
    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      await courseApi.publishCourse(courseId);
      await loadCourseBundle(courseId);
      setNotice('Course published to the public catalog!');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleArchive = async () => {
    if (!courseId) return;
    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      await courseApi.archiveCourse(courseId);
      await loadCourseBundle(courseId);
      setNotice('Course archived.');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <DashboardShell title={isEditing ? 'Edit Course & Curriculum' : 'Create Course Wizard'}>
      {loading ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
          Loading course editor...
        </div>
      ) : (
        <div className="space-y-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <Link to="/instructor/courses" className="text-sm font-medium text-indigo-600 hover:text-indigo-500">
              ← Back to My Courses
            </Link>
            {course && (
              <div className="flex items-center gap-2">
                <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
                  Status: {course.status}
                </span>
                <Link
                  to={`/courses/${course.slug}`}
                  className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Preview
                </Link>
                {course.status !== 'PUBLISHED' && (
                  <button
                    type="button"
                    disabled={saving || !readiness?.ready}
                    onClick={() => void handlePublish()}
                    className="rounded-lg bg-teal-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-teal-700 disabled:opacity-50"
                  >
                    Publish course
                  </button>
                )}
                {course.status !== 'ARCHIVED' && (
                  <button
                    type="button"
                    disabled={saving}
                    onClick={() => void handleArchive()}
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100 disabled:opacity-50"
                  >
                    Archive
                  </button>
                )}
              </div>
            )}
          </div>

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

          {!isEditing && (
            <div className="flex gap-2">
              {[1, 2, 3].map((n) => (
                <button
                  key={n}
                  type="button"
                  onClick={() => setStep(n)}
                  className={`rounded-full px-4 py-1.5 text-xs font-semibold ${
                    step === n ? 'bg-indigo-600 text-white' : 'bg-white text-slate-600 border border-slate-200'
                  }`}
                >
                  {n === 1 ? '1. Basics' : n === 2 ? '2. Details' : '3. Outcomes & Prerequisites'}
                </button>
              ))}
            </div>
          )}

          <form
            onSubmit={(e) => void handleSaveCourse(e)}
            className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs"
            noValidate
          >
            {(isEditing || step === 1) && (
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="sm:col-span-2">
                  <label htmlFor="title" className="block text-sm font-medium text-slate-700">
                    Course title
                  </label>
                  <input
                    id="title"
                    type="text"
                    required
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    placeholder="Java Programming Fundamentals"
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                  {fieldErrors.title && <p className="mt-1 text-xs text-rose-600">{fieldErrors.title}</p>}
                </div>

                <div>
                  <label htmlFor="slug" className="block text-sm font-medium text-slate-700">
                    Slug (optional — auto-generated)
                  </label>
                  <input
                    id="slug"
                    type="text"
                    value={slug}
                    onChange={(e) => setSlug(e.target.value)}
                    placeholder="java-programming-fundamentals"
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono outline-none focus:border-indigo-600"
                  />
                  {fieldErrors.slug && <p className="mt-1 text-xs text-rose-600">{fieldErrors.slug}</p>}
                </div>

                <div>
                  <label htmlFor="categoryId" className="block text-sm font-medium text-slate-700">
                    Category
                  </label>
                  <select
                    id="categoryId"
                    value={categoryId}
                    onChange={(e) => setCategoryId(e.target.value)}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="sm:col-span-2">
                  <label htmlFor="description" className="block text-sm font-medium text-slate-700">
                    Description
                  </label>
                  <textarea
                    id="description"
                    rows={4}
                    required
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    placeholder="Describe what learners will master in this course (min 20 characters)..."
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                  {fieldErrors.description && <p className="mt-1 text-xs text-rose-600">{fieldErrors.description}</p>}
                </div>
              </div>
            )}

            {(isEditing || step === 2) && (
              <div className="grid gap-4 sm:grid-cols-3">
                <div>
                  <label htmlFor="difficulty" className="block text-sm font-medium text-slate-700">
                    Difficulty
                  </label>
                  <select
                    id="difficulty"
                    value={difficulty}
                    onChange={(e) => setDifficulty(e.target.value as CourseDifficulty)}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="BEGINNER">Beginner</option>
                    <option value="INTERMEDIATE">Intermediate</option>
                    <option value="ADVANCED">Advanced</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="language" className="block text-sm font-medium text-slate-700">
                    Language
                  </label>
                  <input
                    id="language"
                    type="text"
                    value={language}
                    onChange={(e) => setLanguage(e.target.value)}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label htmlFor="duration" className="block text-sm font-medium text-slate-700">
                    Estimated duration (minutes)
                  </label>
                  <input
                    id="duration"
                    type="number"
                    min={0}
                    value={estimatedDurationMinutes}
                    onChange={(e) => setEstimatedDurationMinutes(e.target.value)}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div className="sm:col-span-3">
                  <label htmlFor="thumbnailUrl" className="block text-sm font-medium text-slate-700">
                    Thumbnail URL (optional)
                  </label>
                  <input
                    id="thumbnailUrl"
                    type="url"
                    value={thumbnailUrl}
                    onChange={(e) => setThumbnailUrl(e.target.value)}
                    placeholder="https://..."
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
            )}

            {(isEditing || step === 3) && (
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="outcomes" className="block text-sm font-medium text-slate-700">
                    Learning outcomes (one per line)
                  </label>
                  <textarea
                    id="outcomes"
                    rows={4}
                    value={outcomesText}
                    onChange={(e) => setOutcomesText(e.target.value)}
                    placeholder={'Understand Java syntax and OOP\nBuild clean REST services'}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label htmlFor="prerequisites" className="block text-sm font-medium text-slate-700">
                    Prerequisites (one per line)
                  </label>
                  <textarea
                    id="prerequisites"
                    rows={4}
                    value={prerequisitesText}
                    onChange={(e) => setPrerequisitesText(e.target.value)}
                    placeholder={'Basic computer literacy\nNo prior Java required'}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
            )}

            <div className="flex items-center justify-between border-t border-slate-100 pt-4">
              {!isEditing && step > 1 ? (
                <button
                  type="button"
                  onClick={() => setStep((s) => s - 1)}
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700"
                >
                  Previous step
                </button>
              ) : (
                <span />
              )}

              {!isEditing && step < 3 ? (
                <button
                  type="button"
                  onClick={() => setStep((s) => s + 1)}
                  className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
                >
                  Next step
                </button>
              ) : (
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
                >
                  {saving ? 'Saving...' : isEditing ? 'Save course changes' : 'Create draft course'}
                </button>
              )}
            </div>
          </form>

          {isEditing && course && (
            <div className="grid gap-6 lg:grid-cols-12">
              <section className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs lg:col-span-8">
                <h2 className="text-lg font-bold text-slate-900">Curriculum Section Builder</h2>

                <form onSubmit={(e) => void handleSaveSection(e)} className="grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-12">
                  <input
                    type="text"
                    required
                    value={newSectionTitle}
                    onChange={(e) => setNewSectionTitle(e.target.value)}
                    placeholder="Section title"
                    className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm sm:col-span-5"
                  />
                  <input
                    type="text"
                    value={newSectionDesc}
                    onChange={(e) => setNewSectionDesc(e.target.value)}
                    placeholder="Short description (optional)"
                    className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm sm:col-span-4"
                  />
                  <input
                    type="number"
                    min={0}
                    value={newSectionMinutes}
                    onChange={(e) => setNewSectionMinutes(e.target.value)}
                    placeholder="Min"
                    className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm sm:col-span-1"
                  />
                  <button
                    type="submit"
                    disabled={sectionBusy}
                    className="rounded-lg bg-indigo-600 px-3 py-2 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 sm:col-span-2"
                  >
                    {editingSectionId ? 'Update' : 'Add'}
                  </button>
                </form>

                {sections.length === 0 ? (
                  <p className="text-sm text-slate-500">No sections added yet.</p>
                ) : (
                  <ol className="divide-y divide-slate-100">
                    {sections.map((s, idx) => (
                      <li key={s.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                        <div>
                          <p className="text-sm font-semibold text-slate-900">
                            {idx + 1}. {s.title}{' '}
                            <span className="text-xs font-normal text-slate-500">({s.estimatedDurationMinutes}m)</span>
                          </p>
                          {s.description && <p className="text-xs text-slate-600">{s.description}</p>}
                        </div>
                        <div className="flex gap-1.5">
                          <button
                            type="button"
                            disabled={sectionBusy || idx === 0}
                            onClick={() => void moveSection(idx, -1)}
                            className="rounded border border-slate-300 px-2 py-1 text-xs disabled:opacity-40"
                          >
                            ↑
                          </button>
                          <button
                            type="button"
                            disabled={sectionBusy || idx === sections.length - 1}
                            onClick={() => void moveSection(idx, 1)}
                            className="rounded border border-slate-300 px-2 py-1 text-xs disabled:opacity-40"
                          >
                            ↓
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setEditingSectionId(s.id);
                              setNewSectionTitle(s.title);
                              setNewSectionDesc(s.description || '');
                              setNewSectionMinutes(String(s.estimatedDurationMinutes));
                            }}
                            className="rounded border border-indigo-200 bg-indigo-50 px-2 py-1 text-xs font-medium text-indigo-700"
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            disabled={sectionBusy}
                            onClick={() => void handleDeleteSection(s.id)}
                            className="rounded border border-rose-200 bg-rose-50 px-2 py-1 text-xs font-medium text-rose-700"
                          >
                            Delete
                          </button>
                        </div>
                      </li>
                    ))}
                  </ol>
                )}
              </section>

              <aside className="space-y-4 lg:col-span-4">
                {readiness && (
                  <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                    <h3 className="text-sm font-bold text-slate-900">Publication Readiness</h3>
                    <ul className="mt-3 space-y-2 text-xs">
                      {readiness.checks.map((c) => (
                        <li key={c.code} className="flex items-start gap-2">
                          <span className={c.passed ? 'font-bold text-teal-600' : 'font-bold text-rose-600'}>
                            {c.passed ? '✓' : '✗'}
                          </span>
                          <div>
                            <p className="font-medium text-slate-800">{c.label}</p>
                            <p className="text-slate-500">{c.detail}</p>
                          </div>
                        </li>
                      ))}
                    </ul>
                  </section>
                )}

                <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                  <h3 className="text-sm font-bold text-slate-900">Publication History</h3>
                  {history.length === 0 ? (
                    <p className="mt-2 text-xs text-slate-500">No history records yet.</p>
                  ) : (
                    <ul className="mt-3 space-y-2.5 text-xs">
                      {history.map((h) => (
                        <li key={h.id} className="border-b border-slate-100 pb-2 last:border-b-0">
                          <p className="font-semibold text-slate-800">
                            {h.fromStatus ? `${h.fromStatus} → ${h.toStatus}` : `Created as ${h.toStatus}`}
                          </p>
                          {h.note && <p className="text-slate-600">{h.note}</p>}
                          <p className="text-slate-400">
                            {h.actorRole} · {new Date(h.createdAt).toLocaleString()}
                          </p>
                        </li>
                      ))}
                    </ul>
                  )}
                </section>
              </aside>
            </div>
          )}

          {isEditing && course && (
            <>
              <CourseLessonsPanel
                courseId={course.id}
                sections={course.sections}
                onChanged={() => void loadCourseBundle(course.id)}
              />
              <CourseAssessmentsPanel courseId={course.id} />
            </>
          )}
        </div>
      )}
    </DashboardShell>
  );
}
