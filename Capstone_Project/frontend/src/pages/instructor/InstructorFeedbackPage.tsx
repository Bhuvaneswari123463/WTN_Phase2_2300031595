import { useEffect, useState } from 'react';
import { courseApi } from '../../api/courseApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { Course } from '../../types/course';
import type { CourseReview } from '../../types/enrollment';

export function InstructorFeedbackPage() {
  const [courses, setCourses] = useState<Course[]>([]);
  const [courseId, setCourseId] = useState('');
  const [rating, setRating] = useState<number | ''>('');
  const [reviews, setReviews] = useState<CourseReview[]>([]);
  const [replyDrafts, setReplyDrafts] = useState<Record<string, string>>({});
  const [savingId, setSavingId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    void courseApi.listInstructorCourses({ page: 0, size: 50 }).then((r) => setCourses(r.content)).catch(() => {});
  }, []);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await enrollmentApi.getInstructorReviews({
        courseId: courseId || undefined,
        rating: rating === '' ? undefined : rating,
        page: 0,
        size: 20,
      });
      setReviews(res.content);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [courseId, rating]);

  const handleReply = async (reviewId: string) => {
    const text = (replyDrafts[reviewId] || '').trim();
    if (!text) return;
    setSavingId(reviewId);
    setError(null);
    setNotice(null);
    try {
      await enrollmentApi.replyToReview(reviewId, text);
      setNotice('Reply saved.');
      setReplyDrafts((prev) => ({ ...prev, [reviewId]: '' }));
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSavingId(null);
    }
  };

  return (
    <DashboardShell title="Course Feedback & Reviews">
      <div className="space-y-6">
        <div className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
          <select value={courseId} onChange={(e) => setCourseId(e.target.value)} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="">All owned courses</option>
            {courses.map((c) => (
              <option key={c.id} value={c.id}>{c.title}</option>
            ))}
          </select>
          <select value={rating} onChange={(e) => setRating(e.target.value ? Number(e.target.value) : '')} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="">All ratings</option>
            {[5, 4, 3, 2, 1].map((n) => (
              <option key={n} value={n}>{n} star(s)</option>
            ))}
          </select>
        </div>

        {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}
        {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">{notice}</div>}

        {loading ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">Loading feedback...</div>
        ) : reviews.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">No student reviews received yet.</div>
        ) : (
          <div className="space-y-4">
            {reviews.map((r) => (
              <article key={r.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
                <div className="flex items-center justify-between gap-2">
                  <p className="font-semibold text-slate-900">{r.studentName}</p>
                  <span className="text-sm font-bold text-amber-600">{'★'.repeat(r.rating)}{'☆'.repeat(5 - r.rating)}</span>
                </div>
                <p className="mt-2 text-sm text-slate-700">{r.comment || 'No written comment.'}</p>
                {r.reply && (
                  <div className="mt-3 rounded-lg border border-indigo-100 bg-indigo-50/60 p-3 text-xs text-slate-700">
                    <span className="font-semibold text-indigo-700">Your reply:</span> {r.reply.replyText}
                  </div>
                )}
                <div className="mt-3 flex gap-2">
                  <input
                    type="text"
                    value={replyDrafts[r.id] || ''}
                    onChange={(e) => setReplyDrafts((prev) => ({ ...prev, [r.id]: e.target.value }))}
                    placeholder={r.reply ? 'Update your reply...' : 'Write a reply...'}
                    className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  />
                  <button
                    type="button"
                    disabled={savingId === r.id}
                    onClick={() => void handleReply(r.id)}
                    className="rounded-lg bg-indigo-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                  >
                    {savingId === r.id ? 'Saving...' : 'Reply'}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
