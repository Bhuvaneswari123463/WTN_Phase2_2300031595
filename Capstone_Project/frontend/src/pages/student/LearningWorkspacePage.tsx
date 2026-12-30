import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { contentApi } from '../../api/contentApi';
import { courseApi } from '../../api/courseApi';
import { extractApiError } from '../../api/httpClient';
import type { Lesson, LessonMaterial, ProgressSummary } from '../../types/content';
import type { Course } from '../../types/course';

export function LearningWorkspacePage() {
  const { courseId } = useParams<{ courseId: string }>();
  const [course, setCourse] = useState<Course | null>(null);
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [progress, setProgress] = useState<ProgressSummary | null>(null);
  const [selectedLessonId, setSelectedLessonId] = useState<string | null>(null);
  const [videoUrls, setVideoUrls] = useState<Record<string, string>>({});
  const [pdfUrls, setPdfUrls] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [toggling, setToggling] = useState(false);

  const loadWorkspace = async (id: string) => {
    setLoading(true);
    setError(null);
    try {
      const [c, ls, prog] = await Promise.all([
        courseApi.getCourseDetail(id),
        contentApi.listCourseLessons(id),
        contentApi.getProgress(id),
      ]);
      setCourse(c);
      setLessons(ls);
      setProgress(prog);
      if (ls.length > 0) {
        const resume = prog.lastAccessedLessonId && ls.some((l) => l.id === prog.lastAccessedLessonId)
          ? prog.lastAccessedLessonId
          : ls[0].id;
        setSelectedLessonId(resume);
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (courseId) void loadWorkspace(courseId);
  }, [courseId]);

  const currentLesson = lessons.find((l) => l.id === selectedLessonId) || null;
  const currentIdx = currentLesson ? lessons.findIndex((l) => l.id === currentLesson.id) : -1;
  const completedSet = new Set(
    (progress?.lessons || []).filter((l) => l.completed).map((l) => l.lessonId),
  );

  // Fetch short-lived stream tickets (never long-lived JWT in URLs!) for video & PDF preview.
  useEffect(() => {
    if (!currentLesson) return;
    currentLesson.materials.forEach(async (m: LessonMaterial) => {
      if (m.isVideo && !videoUrls[m.assetId]) {
        try {
          const ticket = await contentApi.issueStreamTicket(m.assetId);
          setVideoUrls((prev) => ({ ...prev, [m.assetId]: ticket.streamUrl }));
        } catch {
          // handled gracefully by fallback UI
        }
      }
      if (m.isPdf && !pdfUrls[m.assetId]) {
        try {
          const ticket = await contentApi.issueStreamTicket(m.assetId);
          setPdfUrls((prev) => ({ ...prev, [m.assetId]: ticket.streamUrl }));
        } catch {
          // download fallback remains available
        }
      }
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentLesson?.id]);

  const handleToggleComplete = async () => {
    if (!courseId || !currentLesson) return;
    setToggling(true);
    setError(null);
    try {
      const next = !completedSet.has(currentLesson.id);
      const updated = await contentApi.setLessonComplete(courseId, currentLesson.id, next);
      setProgress(updated);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setToggling(false);
    }
  };

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 text-sm text-slate-500">
        Loading learning workspace...
      </div>
    );
  }

  if (error && !course) {
    return (
      <div className="mx-auto max-w-xl px-6 py-16">
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
          <p className="font-semibold">{error}</p>
          <Link to="/student/my-learning" className="mt-3 inline-block font-semibold text-indigo-600 hover:underline">
            ← Back to My Learning
          </Link>
        </div>
      </div>
    );
  }

  const pct = Number(progress?.progressPercentage ?? 0);

  return (
    <div className="flex min-h-screen flex-col bg-slate-50 lg:flex-row">
      {/* Sidebar */}
      <aside className="w-full shrink-0 border-b border-slate-200 bg-white lg:w-80 lg:border-b-0 lg:border-r">
        <div className="border-b border-slate-200 p-5">
          <Link to="/student/my-learning" className="text-xs font-semibold text-indigo-600 hover:underline">
            ← My Learning
          </Link>
          <h1 className="mt-2 text-base font-bold text-slate-900">{course?.title}</h1>
          <p className="text-xs text-slate-500">{course?.instructorName}</p>
          <div className="mt-3">
            <div className="flex justify-between text-xs text-slate-600">
              <span>Lesson Progress</span>
              <span className="font-semibold tabular-nums">{pct.toFixed(0)}%</span>
            </div>
            <div className="mt-1 h-2 w-full overflow-hidden rounded-full bg-slate-100">
              <div className="h-full rounded-full bg-teal-600 transition-all" style={{ width: `${Math.min(100, pct)}%` }} />
            </div>
            <p className="mt-1 text-[11px] text-slate-500">
              {progress?.completedLessonsCount ?? 0} / {progress?.totalLessonsSnapshot ?? 0} required lesson(s) complete
            </p>
            <Link
              to={`/learn/${courseId}/assessments`}
              className="mt-3 block w-full rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-2 text-center text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
            >
              Assignments & Quizzes →
            </Link>
          </div>
        </div>

        <nav className="max-h-[70vh] overflow-y-auto p-3">
          {(course?.sections || []).map((section, sIdx) => {
            const secLessons = lessons.filter((l) => l.sectionId === section.id);
            return (
              <div key={section.id} className="mb-4">
                <p className="px-2 py-1 text-xs font-bold uppercase tracking-wide text-slate-500">
                  {sIdx + 1}. {section.title}
                </p>
                {secLessons.length === 0 ? (
                  <p className="px-2 py-1 text-xs text-slate-400">No published lessons</p>
                ) : (
                  <ul className="mt-1 space-y-1">
                    {secLessons.map((l) => {
                      const active = l.id === currentLesson?.id;
                      const done = completedSet.has(l.id);
                      return (
                        <li key={l.id}>
                          <button
                            type="button"
                            onClick={() => setSelectedLessonId(l.id)}
                            className={`flex w-full items-start gap-2 rounded-lg px-2.5 py-2 text-left text-xs transition ${
                              active
                                ? 'bg-indigo-50 font-semibold text-indigo-800'
                                : 'text-slate-700 hover:bg-slate-100'
                            }`}
                          >
                            <span className={`mt-0.5 inline-flex h-4 w-4 shrink-0 items-center justify-center rounded-full text-[10px] ${
                              done ? 'bg-teal-600 text-white' : 'border border-slate-300 text-transparent'
                            }`}>
                              ✓
                            </span>
                            <span className="flex-1">
                              {l.title}
                              <span className="mt-0.5 block text-[10px] font-normal text-slate-400">
                                {l.lessonType} {!l.requiredForCompletion ? '· Optional' : ''}
                              </span>
                            </span>
                          </button>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </div>
            );
          })}
        </nav>
      </aside>

      {/* Main content */}
      <main className="flex-1 p-6 lg:p-10">
        {error && (
          <div role="alert" className="mb-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}
        {!currentLesson ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
            No lessons are available yet for this course.
          </div>
        ) : (
          <div className="mx-auto max-w-4xl space-y-6">
            <header className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2 text-xs">
                  <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 font-semibold text-indigo-700">
                    {currentLesson.lessonType}
                  </span>
                  {!currentLesson.requiredForCompletion && (
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-medium text-slate-600">Optional</span>
                  )}
                </div>
                <h2 className="mt-2 text-2xl font-bold text-slate-900">{currentLesson.title}</h2>
                {currentLesson.description && (
                  <p className="mt-1 text-sm text-slate-600">{currentLesson.description}</p>
                )}
              </div>
              <button
                type="button"
                disabled={toggling}
                onClick={() => void handleToggleComplete()}
                className={`rounded-lg px-4 py-2 text-sm font-semibold transition ${
                  completedSet.has(currentLesson.id)
                    ? 'bg-teal-600 text-white hover:bg-teal-700'
                    : 'border border-teal-600 text-teal-700 hover:bg-teal-50'
                }`}
              >
                {toggling
                  ? 'Updating...'
                  : completedSet.has(currentLesson.id)
                    ? '✓ Completed'
                    : 'Mark as Complete'}
              </button>
            </header>

            {currentLesson.materials.filter((m) => m.isVideo).map((m) => (
              <div key={m.id} className="overflow-hidden rounded-2xl border border-slate-200 bg-black shadow-sm">
                {videoUrls[m.assetId] ? (
                  <video
                    controls
                    preload="metadata"
                    className="aspect-video w-full"
                    src={videoUrls[m.assetId]}
                  >
                    Your browser does not support HTML5 video playback.
                  </video>
                ) : (
                  <div className="flex aspect-video items-center justify-center text-sm text-slate-300">
                    Preparing secure video stream...
                  </div>
                )}
              </div>
            ))}

            {currentLesson.textContent && (
              <article className="whitespace-pre-line rounded-2xl border border-slate-200 bg-white p-6 text-sm leading-7 text-slate-800 shadow-xs">
                {currentLesson.textContent}
              </article>
            )}

            {currentLesson.materials.filter((m) => m.isPdf).map((m) => (
              <div key={m.id} className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
                <div className="flex items-center justify-between border-b border-slate-200 px-4 py-2.5 text-xs">
                  <span className="font-semibold text-slate-800">{m.title} ({m.originalFilename})</span>
                  <button
                    type="button"
                    onClick={() => void contentApi.downloadFile(m.assetId, m.originalFilename)}
                    className="font-semibold text-indigo-600 hover:underline"
                  >
                    Download PDF
                  </button>
                </div>
                {pdfUrls[m.assetId] && (
                  <iframe
                    title={m.title}
                    src={pdfUrls[m.assetId]}
                    className="h-[520px] w-full"
                  />
                )}
              </div>
            ))}

            {currentLesson.materials.length > 0 && (
              <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                <h3 className="text-sm font-bold text-slate-900">Downloadable Resources</h3>
                <ul className="mt-3 divide-y divide-slate-100">
                  {currentLesson.materials.map((m) => (
                    <li key={m.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
                      <div>
                        <p className="font-medium text-slate-800">{m.title}</p>
                        <p className="text-xs text-slate-500">
                          {m.originalFilename} · {(m.fileSizeBytes / 1024).toFixed(1)} KB
                        </p>
                      </div>
                      {m.downloadable && (
                        <button
                          type="button"
                          onClick={() => void contentApi.downloadFile(m.assetId, m.originalFilename)}
                          className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                        >
                          Download
                        </button>
                      )}
                    </li>
                  ))}
                </ul>
              </section>
            )}

            <div className="flex items-center justify-between border-t border-slate-200 pt-4">
              <button
                type="button"
                disabled={currentIdx <= 0}
                onClick={() => setSelectedLessonId(lessons[currentIdx - 1].id)}
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 disabled:opacity-40"
              >
                ← Previous Lesson
              </button>
              <button
                type="button"
                disabled={currentIdx < 0 || currentIdx >= lessons.length - 1}
                onClick={() => setSelectedLessonId(lessons[currentIdx + 1].id)}
                className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40"
              >
                Next Lesson →
              </button>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
