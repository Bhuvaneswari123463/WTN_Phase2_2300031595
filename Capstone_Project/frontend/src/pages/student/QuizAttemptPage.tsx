import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { assessmentApi } from '../../api/assessmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type { AttemptQuestion, QuizAttemptResult, QuizAttemptView } from '../../types/assessment';

export function QuizAttemptPage() {
  const { courseId = '', quizId = '' } = useParams();
  const [attempt, setAttempt] = useState<QuizAttemptView | null>(null);
  const [result, setResult] = useState<QuizAttemptResult | null>(null);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [remaining, setRemaining] = useState(0);
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const startOrResume = async () => {
    setError(null);
    setResult(null);
    try {
      const view = await assessmentApi.startQuizAttempt(quizId);
      setAttempt(view);
      setRemaining(view.remainingSeconds);
      setCurrentIdx(0);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  useEffect(() => {
    void startOrResume();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [quizId]);

  useEffect(() => {
    if (!attempt || result) return;
    const t = window.setInterval(() => {
      const secs = Math.max(0, Math.floor((new Date(attempt.expiresAt).getTime() - Date.now()) / 1000));
      setRemaining(secs);
      if (secs === 0) {
        window.clearInterval(t);
        void handleSubmit(true);
      }
    }, 1000);
    return () => window.clearInterval(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [attempt, result]);

  const updateLocal = (q: AttemptQuestion, selectedOptionIds: string[], flagged?: boolean) => {
    if (!attempt) return;
    const updatedQs = attempt.questions.map((item) =>
      item.id === q.id
        ? { ...item, selectedOptionIds, flaggedForReview: flagged ?? item.flaggedForReview }
        : item
    );
    setAttempt({ ...attempt, questions: updatedQs });
    void autosave(attempt.attemptId, q.id, selectedOptionIds, flagged ?? q.flaggedForReview);
  };

  const autosave = async (attemptId: string, questionId: string, selectedOptionIds: string[], flaggedForReview: boolean) => {
    setSaving(true);
    try {
      await assessmentApi.saveAnswers(attemptId, [{ questionId, selectedOptionIds, flaggedForReview }]);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleSubmit = async (auto = false) => {
    if (!attempt || submitting) return;
    if (!auto && !window.confirm('Submit this quiz attempt now? You cannot change answers after submission.')) return;
    setSubmitting(true);
    setError(null);
    try {
      const res = await assessmentApi.submitAttempt(attempt.attemptId);
      setResult(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  const formatTime = (s: number) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;

  if (result) {
    return (
      <DashboardShell title={`Quiz Result — ${result.quizTitle}`}>
        <div className="mx-auto max-w-3xl space-y-6">
          <div className={`rounded-2xl border p-6 ${result.passed ? 'border-teal-200 bg-teal-50' : 'border-rose-200 bg-rose-50'}`}>
            <p className="text-xs font-bold uppercase tracking-wide text-slate-600">
              Attempt #{result.attemptNumber} of {result.maxAttempts} {result.autoSubmitted ? '· Auto-submitted on expiry' : ''}
            </p>
            <h2 className="mt-1 text-3xl font-extrabold text-slate-900">
              {Number(result.percentage).toFixed(2)}% — {result.passed ? 'PASSED' : 'NOT PASSED'}
            </h2>
            <p className="mt-1 text-sm text-slate-700">
              Score: {result.obtainedMarks} / {result.totalMarks} marks · Required: {result.passingPercentage}% · Remaining attempts: {result.remainingAttempts}
            </p>
            <div className="mt-4 flex flex-wrap gap-3">
              <Link to={`/learn/${courseId}`} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
                Back to Course
              </Link>
              {!result.passed && result.remainingAttempts > 0 && (
                <button type="button" onClick={() => void startOrResume()} className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-50">
                  Retake Quiz
                </button>
              )}
            </div>
          </div>

          {result.reviewAllowed && result.questionReviews.length > 0 && (
            <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6">
              <h3 className="font-bold text-slate-900">Answer Review</h3>
              {result.questionReviews.map((qr, i) => (
                <div key={qr.questionId} className="rounded-xl border border-slate-200 p-4 text-sm">
                  <div className="flex justify-between gap-2">
                    <p className="font-semibold text-slate-900">{i + 1}. {qr.questionText}</p>
                    <span className={`font-bold ${qr.correct ? 'text-teal-700' : 'text-rose-700'}`}>
                      {qr.awardedMarks} / {qr.marks}
                    </span>
                  </div>
                  {qr.explanation && <p className="mt-1 text-xs text-slate-600">Explanation: {qr.explanation}</p>}
                </div>
              ))}
            </div>
          )}
        </div>
      </DashboardShell>
    );
  }

  const currentQ = attempt?.questions[currentIdx];

  return (
    <DashboardShell title={attempt?.quizTitle || 'Quiz Attempt'}>
      <div className="space-y-4">
        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}{' '}
            <Link to={`/learn/${courseId}`} className="font-semibold underline">Return to course</Link>
          </div>
        )}
        {!attempt ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
            Loading quiz attempt...
          </div>
        ) : (
          <div className="grid gap-6 lg:grid-cols-12">
            <aside className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-3">
              <div>
                <p className="text-xs font-semibold uppercase text-slate-500">Time Remaining</p>
                <p className={`mt-1 text-3xl font-extrabold tabular-nums ${remaining < 60 ? 'text-rose-600' : 'text-slate-900'}`}>
                  {formatTime(remaining)}
                </p>
                <p className="mt-1 text-xs text-slate-500">{saving ? 'Saving answers...' : 'All changes autosaved'}</p>
              </div>
              <div>
                <p className="mb-2 text-xs font-semibold text-slate-600">Questions</p>
                <div className="grid grid-cols-5 gap-2">
                  {attempt.questions.map((q, idx) => {
                    const answered = q.selectedOptionIds.length > 0;
                    return (
                      <button
                        key={q.id}
                        type="button"
                        onClick={() => setCurrentIdx(idx)}
                        className={`rounded-lg py-2 text-xs font-bold ${
                          idx === currentIdx
                            ? 'bg-indigo-600 text-white'
                            : q.flaggedForReview
                              ? 'bg-amber-100 text-amber-800'
                              : answered
                                ? 'bg-teal-100 text-teal-800'
                                : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {idx + 1}
                      </button>
                    );
                  })}
                </div>
              </div>
              <button
                type="button"
                disabled={submitting}
                onClick={() => void handleSubmit(false)}
                className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
              >
                {submitting ? 'Submitting...' : 'Submit Quiz'}
              </button>
            </aside>

            <section className="rounded-2xl border border-slate-200 bg-white p-6 lg:col-span-9">
              {currentQ && (
                <div className="space-y-5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs font-semibold uppercase tracking-wide text-indigo-700">
                      Question {currentIdx + 1} of {attempt.questions.length} · {currentQ.questionType.replace('_', ' ')} · {currentQ.marks} marks
                    </span>
                    <button
                      type="button"
                      onClick={() => updateLocal(currentQ, currentQ.selectedOptionIds, !currentQ.flaggedForReview)}
                      className={`rounded-full px-3 py-1 text-xs font-semibold ${
                        currentQ.flaggedForReview ? 'bg-amber-100 text-amber-800' : 'bg-slate-100 text-slate-600'
                      }`}
                    >
                      {currentQ.flaggedForReview ? 'Flagged' : 'Flag for review'}
                    </button>
                  </div>
                  <h2 className="text-lg font-bold text-slate-900">{currentQ.questionText}</h2>
                  <div className="space-y-2.5">
                    {currentQ.options.map((opt) => {
                      const checked = currentQ.selectedOptionIds.includes(opt.id);
                      return (
                        <label
                          key={opt.id}
                          className={`flex cursor-pointer items-center gap-3 rounded-xl border p-3.5 text-sm transition ${
                            checked ? 'border-indigo-600 bg-indigo-50 font-medium text-indigo-950' : 'border-slate-200 hover:bg-slate-50'
                          }`}
                        >
                          <input
                            type={currentQ.questionType === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'}
                            name={`q-${currentQ.id}`}
                            checked={checked}
                            onChange={() => {
                              const next = currentQ.questionType === 'MULTIPLE_CHOICE'
                                ? (checked ? currentQ.selectedOptionIds.filter((x) => x !== opt.id) : [...currentQ.selectedOptionIds, opt.id])
                                : [opt.id];
                              updateLocal(currentQ, next);
                            }}
                          />
                          <span>{opt.optionText}</span>
                        </label>
                      );
                    })}
                  </div>
                  <div className="flex justify-between border-t border-slate-100 pt-4">
                    <button
                      type="button"
                      disabled={currentIdx === 0}
                      onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
                      className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 disabled:opacity-40"
                    >
                      Previous
                    </button>
                    <button
                      type="button"
                      disabled={currentIdx >= attempt.questions.length - 1}
                      onClick={() => setCurrentIdx((i) => Math.min(attempt.questions.length - 1, i + 1))}
                      className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40"
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </section>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
