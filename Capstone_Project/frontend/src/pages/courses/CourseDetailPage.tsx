import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { courseApi } from '../../api/courseApi';
import { contentApi } from '../../api/contentApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { useAuth } from '../../context/AuthContext';
import type { Lesson } from '../../types/content';
import type { Course } from '../../types/course';
import type { CourseReview, CourseReviewsPage, EnrollmentStatusCheck } from '../../types/enrollment';

export function CourseDetailPage() {
  const { idOrSlug } = useParams<{ idOrSlug: string }>();
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const [course, setCourse] = useState<Course | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusCheck, setStatusCheck] = useState<EnrollmentStatusCheck | null>(null);
  const [reviewsPage, setReviewsPage] = useState<CourseReviewsPage | null>(null);
  const [outline, setOutline] = useState<Lesson[]>([]);
  const [previewLesson, setPreviewLesson] = useState<Lesson | null>(null);
  const [enrolling, setEnrolling] = useState(false);
  const [enrollMessage, setEnrollMessage] = useState<string | null>(null);
  const [enrollError, setEnrollError] = useState<string | null>(null);

  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [editingReviewId, setEditingReviewId] = useState<string | null>(null);
  const [submittingReview, setSubmittingReview] = useState(false);

  const loadCourseExtras = async (courseId: string) => {
    try {
      const [revs, ol] = await Promise.all([
        enrollmentApi.getCourseReviews(courseId, { page: 0, size: 10 }),
        contentApi.listPublicOutline(courseId),
      ]);
      setReviewsPage(revs);
      setOutline(ol);
    } catch {
      setReviewsPage(null);
      setOutline([]);
    }
    if (isAuthenticated && user?.role === 'STUDENT') {
      try {
        const st = await enrollmentApi.getCourseStatus(courseId);
        setStatusCheck(st);
      } catch {
        setStatusCheck(null);
      }
    } else {
      setStatusCheck(null);
    }
  };

  useEffect(() => {
    if (!idOrSlug) return;
    let active = true;
    (async () => {
      setLoading(true);
      setError(null);
      try {
        const res = await courseApi.getCourseDetail(idOrSlug);
        if (active) {
          setCourse(res);
          await loadCourseExtras(res.id);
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
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [idOrSlug, isAuthenticated, user?.role]);

  const handleEnroll = async () => {
    if (!course) return;
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    setEnrolling(true);
    setEnrollError(null);
    setEnrollMessage(null);
    try {
      await enrollmentApi.enroll(course.id);
      setEnrollMessage('You are enrolled! Visit My Learning to track progress.');
      await loadCourseExtras(course.id);
    } catch (err) {
      setEnrollError(extractApiError(err).message);
    } finally {
      setEnrolling(false);
    }
  };

  const handleSubmitReview = async (e: FormEvent) => {
    e.preventDefault();
    if (!course) return;
    setSubmittingReview(true);
    setEnrollError(null);
    setEnrollMessage(null);
    try {
      if (editingReviewId) {
        await enrollmentApi.updateReview(editingReviewId, rating, comment);
        setEnrollMessage('Review updated.');
        setEditingReviewId(null);
      } else {
        await enrollmentApi.submitReview(course.id, rating, comment);
        setEnrollMessage('Thank you! Your review has been submitted.');
      }
      setComment('');
      await loadCourseExtras(course.id);
    } catch (err) {
      setEnrollError(extractApiError(err).message);
    } finally {
      setSubmittingReview(false);
    }
  };

  const handleEditReview = (r: CourseReview) => {
    setEditingReviewId(r.id);
    setRating(r.rating);
    setComment(r.comment || '');
  };

  const handleDeleteReview = async (reviewId: string) => {
    if (!course || !window.confirm('Delete your review?')) return;
    setEnrollError(null);
    try {
      await enrollmentApi.deleteReview(reviewId);
      setEnrollMessage('Review deleted.');
      await loadCourseExtras(course.id);
    } catch (err) {
      setEnrollError(extractApiError(err).message);
    }
  };

  const canEdit =
    course && user && (user.role === 'ADMIN' || user.id === course.instructorId);
  const myExistingReview =
    user && reviewsPage?.reviews.content.find((r) => r.studentId === user.id);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-5xl px-6 py-10">
        <Link to="/courses" className="text-sm font-medium text-indigo-600 hover:text-indigo-500">
          ← Back to catalog
        </Link>

        {loading ? (
          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
            Loading course...
          </div>
        ) : error || !course ? (
          <div className="mt-6 rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
            {error || 'Course not found.'}
          </div>
        ) : (
          <div className="mt-6 space-y-6">
            <section className="rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
              {course.thumbnailUrl && (
                <img
                  src={course.thumbnailUrl}
                  alt={course.title}
                  className="mb-6 max-h-64 w-full rounded-xl object-cover"
                />
              )}
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div className="space-y-3">
                  <div className="flex flex-wrap items-center gap-2 text-xs">
                    <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 font-semibold text-indigo-700">
                      {course.category.name}
                    </span>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-medium text-slate-700">
                      {course.difficulty}
                    </span>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-medium text-slate-700">
                      {course.language}
                    </span>
                    {course.status !== 'PUBLISHED' && (
                      <span className="rounded-full bg-amber-100 px-2.5 py-0.5 font-semibold text-amber-800">
                        {course.status}
                      </span>
                    )}
                  </div>
                  <h1 className="text-3xl font-bold tracking-tight text-slate-900">{course.title}</h1>
                  <p className="text-sm text-slate-500">
                    Created by{' '}
                    <Link
                      to={`/instructors/${course.instructorId}`}
                      className="font-semibold text-indigo-600 hover:underline"
                    >
                      {course.instructorName}
                    </Link>{' '}
                    · {course.estimatedDurationMinutes} min total · {course.sections.length} section(s)
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {canEdit && (
                    <Link
                      to={`/instructor/courses/${course.id}/edit`}
                      className="rounded-lg border border-indigo-200 bg-indigo-50 px-4 py-2 text-sm font-semibold text-indigo-700 hover:bg-indigo-100"
                    >
                      Edit course
                    </Link>
                  )}
                  {!isAuthenticated && course.status === 'PUBLISHED' && (
                    <button
                      type="button"
                      onClick={() => navigate('/login')}
                      className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
                    >
                      Sign in to Enroll
                    </button>
                  )}
                  {isAuthenticated && user?.role === 'STUDENT' && statusCheck?.enrolled && (
                    <Link
                      to={`/learn/${course.id}`}
                      className="rounded-lg bg-teal-600 px-5 py-2 text-sm font-semibold text-white hover:bg-teal-700"
                    >
                      Already Enrolled · Continue Learning
                    </Link>
                  )}
                  {isAuthenticated && user?.role === 'STUDENT' && !statusCheck?.enrolled && (
                    <button
                      type="button"
                      disabled={enrolling || course.status !== 'PUBLISHED'}
                      onClick={() => void handleEnroll()}
                      className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                      {enrolling
                        ? 'Enrolling...'
                        : course.status === 'PUBLISHED'
                          ? 'Enroll Now (Free)'
                          : 'Enrollment Unavailable (Draft)'}
                    </button>
                  )}
                </div>
              </div>

              {enrollError && (
                <div role="alert" className="mt-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-sm text-rose-700">
                  {enrollError}
                </div>
              )}
              {enrollMessage && (
                <div className="mt-4 rounded-lg border border-teal-200 bg-teal-50 px-4 py-2.5 text-sm text-teal-800">
                  {enrollMessage}
                </div>
              )}
              {isAuthenticated && user?.role === 'STUDENT' && statusCheck && !statusCheck.enrolled && (
                <p className="mt-3 text-xs text-slate-500">{statusCheck.reason}</p>
              )}

              <p className="mt-6 whitespace-pre-line text-sm leading-6 text-slate-700">
                {course.description}
              </p>
            </section>

            <div className="grid gap-6 md:grid-cols-2">
              <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
                <h2 className="text-base font-bold text-slate-900">What you will learn</h2>
                {course.learningOutcomes.length === 0 ? (
                  <p className="mt-2 text-sm text-slate-500">No learning outcomes listed yet.</p>
                ) : (
                  <ul className="mt-3 space-y-2 text-sm text-slate-700">
                    {course.learningOutcomes.map((item, i) => (
                      <li key={i} className="flex gap-2">
                        <span className="font-bold text-teal-600">✓</span>
                        <span>{item}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
                <h2 className="text-base font-bold text-slate-900">Prerequisites</h2>
                {course.prerequisites.length === 0 ? (
                  <p className="mt-2 text-sm text-slate-500">No prior prerequisites required.</p>
                ) : (
                  <ul className="mt-3 list-disc space-y-2 pl-5 text-sm text-slate-700">
                    {course.prerequisites.map((item, i) => (
                      <li key={i}>{item}</li>
                    ))}
                  </ul>
                )}
              </section>
            </div>

            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <h2 className="text-lg font-bold text-slate-900">Curriculum Outline</h2>
              {course.sections.length === 0 ? (
                <p className="mt-2 text-sm text-slate-500">Curriculum sections have not been added yet.</p>
              ) : (
                <ol className="mt-4 divide-y divide-slate-100">
                  {course.sections.map((section, idx) => {
                    const secLessons = outline.filter((l) => l.sectionId === section.id);
                    return (
                      <li key={section.id} className="py-4">
                        <div className="flex items-start justify-between gap-4">
                          <div>
                            <p className="text-sm font-semibold text-slate-900">
                              {idx + 1}. {section.title}
                            </p>
                            {section.description && (
                              <p className="mt-1 text-xs text-slate-600">{section.description}</p>
                            )}
                          </div>
                          <span className="shrink-0 text-xs text-slate-500">
                            {section.estimatedDurationMinutes} min
                          </span>
                        </div>
                        {secLessons.length > 0 && (
                          <ul className="mt-2.5 space-y-1.5 pl-4">
                            {secLessons.map((l) => (
                              <li key={l.id} className="flex items-center justify-between gap-3 text-xs text-slate-700">
                                <span>
                                  {l.title} <span className="text-slate-400">({l.lessonType})</span>
                                  {l.videoDurationSeconds > 0 && (
                                    <span className="ml-1 text-slate-400">· {Math.ceil(l.videoDurationSeconds / 60)} min</span>
                                  )}
                                </span>
                                {l.previewEnabled && (
                                  <button
                                    type="button"
                                    onClick={async () => {
                                      try {
                                        const full = await contentApi.getPublicPreviewLesson(l.id);
                                        setPreviewLesson(full);
                                      } catch {
                                        setPreviewLesson(l);
                                      }
                                    }}
                                    className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700 hover:bg-indigo-100"
                                  >
                                    Preview
                                  </button>
                                )}
                              </li>
                            ))}
                          </ul>
                        )}
                      </li>
                    );
                  })}
                </ol>
              )}
            </section>

            {previewLesson && (
              <div className="fixed inset-0 z-30 flex items-center justify-center bg-slate-900/50 p-4">
                <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
                  <div className="flex items-start justify-between gap-4">
                    <div>
                      <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                        Public Preview · {previewLesson.lessonType}
                      </span>
                      <h3 className="mt-2 text-lg font-bold text-slate-900">{previewLesson.title}</h3>
                    </div>
                    <button type="button" onClick={() => setPreviewLesson(null)} className="text-sm text-slate-500 hover:text-slate-900">
                      Close
                    </button>
                  </div>
                  {previewLesson.materials.filter((m) => m.isVideo && m.streamUrl).map((m) => (
                    <video key={m.id} controls preload="metadata" className="mt-4 aspect-video w-full rounded-xl bg-black" src={m.streamUrl || undefined} />
                  ))}
                  {previewLesson.textContent && (
                    <p className="mt-4 whitespace-pre-line text-sm leading-6 text-slate-700">{previewLesson.textContent}</p>
                  )}
                </div>
              </div>
            )}
            <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h2 className="text-lg font-bold text-slate-900">Student Reviews & Ratings</h2>
                  <p className="mt-0.5 text-sm text-slate-500">
                    {reviewsPage && reviewsPage.ratingCount > 0
                      ? `${Number(reviewsPage.averageRating).toFixed(2)} out of 5 · ${reviewsPage.ratingCount} review(s)`
                      : 'No reviews yet.'}
                  </p>
                </div>
              </div>

              {isAuthenticated && user?.role === 'STUDENT' && statusCheck?.enrolled && (!myExistingReview || editingReviewId) && (
                <form onSubmit={handleSubmitReview} className="mt-5 space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
                  <div className="flex items-center gap-3">
                    <label htmlFor="rating" className="text-sm font-medium text-slate-700">Your rating</label>
                    <select
                      id="rating"
                      value={rating}
                      onChange={(e) => setRating(Number(e.target.value))}
                      className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm"
                    >
                      {[5, 4, 3, 2, 1].map((n) => (
                        <option key={n} value={n}>{n} star(s)</option>
                      ))}
                    </select>
                  </div>
                  <textarea
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                    rows={3}
                    placeholder="Share your honest feedback about this course..."
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-indigo-600"
                  />
                  <div className="flex gap-2">
                    <button
                      type="submit"
                      disabled={submittingReview}
                      className="rounded-lg bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                    >
                      {submittingReview ? 'Saving...' : editingReviewId ? 'Update Review' : 'Submit Review'}
                    </button>
                    {editingReviewId && (
                      <button
                        type="button"
                        onClick={() => {
                          setEditingReviewId(null);
                          setComment('');
                        }}
                        className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700"
                      >
                        Cancel
                      </button>
                    )}
                  </div>
                </form>
              )}

              {reviewsPage && reviewsPage.reviews.content.length > 0 && (
                <ul className="mt-5 divide-y divide-slate-100">
                  {reviewsPage.reviews.content.map((rev) => (
                    <li key={rev.id} className="py-4">
                      <div className="flex items-center justify-between gap-2">
                        <p className="text-sm font-semibold text-slate-900">{rev.studentName}</p>
                        <span className="text-sm font-bold text-amber-600">
                          {'★'.repeat(rev.rating)}{'☆'.repeat(5 - rev.rating)}
                        </span>
                      </div>
                      {rev.comment && <p className="mt-1.5 text-sm text-slate-700">{rev.comment}</p>}
                      {rev.reply && (
                        <div className="mt-2.5 rounded-lg border border-indigo-100 bg-indigo-50/60 p-3 text-xs text-slate-700">
                          <span className="font-semibold text-indigo-700">Instructor reply:</span> {rev.reply.replyText}
                        </div>
                      )}
                      {user && user.id === rev.studentId && (
                        <div className="mt-2 flex gap-3 text-xs">
                          <button type="button" onClick={() => handleEditReview(rev)} className="font-medium text-indigo-600 hover:underline">Edit</button>
                          <button type="button" onClick={() => void handleDeleteReview(rev.id)} className="font-medium text-rose-600 hover:underline">Delete</button>
                        </div>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        )}
      </div>
    </div>
  );
}
