import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { assessmentApi } from '../../api/assessmentApi';
import { certificateApi } from '../../api/certificateApi';
import { extractApiError, httpClient } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import type {
  AssessmentProgressItem,
  Assignment,
  AssignmentSubmission,
  MyAssignmentSummary,
  Quiz,
  QuizAttemptSummary,
} from '../../types/assessment';

interface ProgressOverview {
  status: string;
  completedLessonsCount: number;
  totalLessonsSnapshot: number;
  lessonProgressPercentage: number;
  completedAssignmentsCount: number;
  totalAssignmentsSnapshot: number;
  completedQuizzesCount: number;
  totalQuizzesSnapshot: number;
  completedRequiredActivities: number;
  totalRequiredActivities: number;
  progressPercentage: number;
  completedAt: string | null;
  assessments: AssessmentProgressItem[];
}

export function StudentCourseAssessmentsPage() {
  const { courseId = '' } = useParams();
  const [progress, setProgress] = useState<ProgressOverview | null>(null);
  const [assignments, setAssignments] = useState<MyAssignmentSummary[]>([]);
  const [quizzes, setQuizzes] = useState<Quiz[]>([]);
  const [quizAttempts, setQuizAttempts] = useState<Record<string, QuizAttemptSummary[]>>({});
  const [activeAssign, setActiveAssign] = useState<Assignment | null>(null);
  const [mySubs, setMySubs] = useState<AssignmentSubmission[]>([]);
  const [textAnswer, setTextAnswer] = useState('');
  const [files, setFiles] = useState<File[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [issuingCert, setIssuingCert] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = async () => {
    setError(null);
    try {
      const [progRes, aList, qList] = await Promise.all([
        httpClient.get<ProgressOverview>(`/enrollments/course/${courseId}/progress`),
        assessmentApi.listMyCourseAssignments(courseId),
        assessmentApi.listCourseQuizzes(courseId),
      ]);
      setProgress(progRes.data);
      setAssignments(aList);
      setQuizzes(qList);
      const attemptEntries = await Promise.all(
        qList.map(async (q) => [q.id, await assessmentApi.getMyAttempts(q.id)] as const)
      );
      setQuizAttempts(Object.fromEntries(attemptEntries));
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [courseId]);

  const openAssignment = async (assignmentId: string) => {
    setError(null);
    setNotice(null);
    try {
      const [detail, subs] = await Promise.all([
        assessmentApi.getAssignment(assignmentId),
        assessmentApi.getMySubmissions(assignmentId),
      ]);
      setActiveAssign(detail);
      setMySubs(subs);
      setTextAnswer('');
      setFiles([]);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeAssign) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      await assessmentApi.submitAssignment(activeAssign.id, textAnswer, files);
      setNotice('Assignment submitted successfully! Your instructor will review and grade it.');
      await openAssignment(activeAssign.id);
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <DashboardShell title="Course Assessments & Completion">
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <Link to={`/learn/${courseId}`} className="text-sm font-semibold text-indigo-600 hover:underline">
            ← Back to Learning Workspace
          </Link>
          <Link to="/student/my-learning" className="text-sm text-slate-600 hover:underline">
            My Learning
          </Link>
        </div>

        {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}
        {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">{notice}</div>}

        {progress && (
          <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Overall Course Progress</p>
                <p className="mt-1 text-3xl font-extrabold tabular-nums text-slate-900">
                  {Number(progress.progressPercentage).toFixed(2)}%
                </p>
                <p className="text-xs text-slate-500">
                  {progress.completedRequiredActivities} of {progress.totalRequiredActivities} required activities completed
                  {progress.completedAt ? ` · Completed on ${new Date(progress.completedAt).toLocaleString()}` : ''}
                </p>
              </div>
              <span className={`rounded-full px-3 py-1 text-xs font-bold ${
                progress.status === 'COMPLETED' ? 'bg-indigo-100 text-indigo-800' : 'bg-teal-50 text-teal-700'
              }`}>
                {progress.status}
              </span>
            </div>
            <div className="mt-4 h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
              <div className="h-full rounded-full bg-indigo-600 transition-all" style={{ width: `${Math.min(100, Number(progress.progressPercentage))}%` }} />
            </div>
            <div className="mt-4 grid gap-3 text-xs sm:grid-cols-3">
              <div className="rounded-xl bg-slate-50 p-3">
                <p className="text-slate-500">Required Lessons</p>
                <p className="mt-0.5 text-base font-bold text-slate-900">{progress.completedLessonsCount} / {progress.totalLessonsSnapshot}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-3">
                <p className="text-slate-500">Required Assignments Passed</p>
                <p className="mt-0.5 text-base font-bold text-slate-900">{progress.completedAssignmentsCount} / {progress.totalAssignmentsSnapshot}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-3">
                <p className="text-slate-500">Required Quizzes Passed</p>
                <p className="mt-0.5 text-base font-bold text-slate-900">{progress.completedQuizzesCount} / {progress.totalQuizzesSnapshot}</p>
              </div>
            </div>
            {progress.status === 'COMPLETED' && (
              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-teal-200 bg-teal-50 p-4">
                <div>
                  <p className="text-sm font-bold text-teal-900">Congratulations — Course Completed!</p>
                  <p className="text-xs text-teal-800">All required lessons, assignments, and quizzes are complete. Claim or view your verified PDF certificate.</p>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={issuingCert}
                    onClick={async () => {
                      setIssuingCert(true);
                      setError(null);
                      try {
                        const cert = await certificateApi.issue(courseId);
                        setNotice(`Certificate ready: ${cert.certificateNumber}`);
                      } catch (err) {
                        setError(extractApiError(err).message);
                      } finally {
                        setIssuingCert(false);
                      }
                    }}
                    className="rounded-lg bg-teal-700 px-3.5 py-2 text-xs font-semibold text-white hover:bg-teal-800 disabled:opacity-60"
                  >
                    {issuingCert ? 'Issuing...' : 'Issue / Claim Certificate'}
                  </button>
                  <Link to="/student/certificates" className="rounded-lg border border-teal-300 bg-white px-3.5 py-2 text-xs font-semibold text-teal-900 hover:bg-teal-100">
                    My Certificates
                  </Link>
                </div>
              </div>
            )}
          </section>
        )}

        <div className="grid gap-6 lg:grid-cols-2">
          <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-slate-900">Assignments</h2>
            {assignments.length === 0 ? (
              <p className="text-sm text-slate-500">No published assignments for this course.</p>
            ) : (
              assignments.map((a) => (
                <div key={a.assignmentId} className="rounded-xl border border-slate-200 p-4">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="font-bold text-slate-900">{a.title}</p>
                      <p className="text-xs text-slate-500">
                        Max {a.maxMarks} · Pass {a.passingMarks} · Attempts: {a.usedAttempts}/{a.maxAttempts}
                        {a.requiredForCompletion ? ' · Required' : ' · Optional'}
                      </p>
                    </div>
                    <span className={`rounded-full px-2 py-0.5 text-[11px] font-bold ${
                      a.passed ? 'bg-teal-100 text-teal-800' : a.latestStatus ? 'bg-amber-100 text-amber-800' : 'bg-slate-100 text-slate-600'
                    }`}>
                      {a.passed ? 'PASSED' : a.latestStatus || 'PENDING'}
                    </span>
                  </div>
                  <button type="button" onClick={() => void openAssignment(a.assignmentId)}
                    className="mt-3 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700">
                    {a.canSubmit ? 'Open & Submit' : 'View Details & Grades'}
                  </button>
                </div>
              ))
            )}
          </section>

          <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-slate-900">Online Quizzes</h2>
            {quizzes.length === 0 ? (
              <p className="text-sm text-slate-500">No published quizzes for this course.</p>
            ) : (
              quizzes.map((q) => {
                const atts = quizAttempts[q.id] || [];
                const passed = atts.some((x) => x.passed);
                const best = atts.reduce((m, x) => Math.max(m, Number(x.percentage || 0)), 0);
                return (
                  <div key={q.id} className="rounded-xl border border-slate-200 p-4">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="font-bold text-slate-900">{q.title}</p>
                        <p className="text-xs text-slate-500">
                          {q.questionCount} questions · {q.durationMinutes} min · Pass {q.passingPercentage}% · Attempts: {atts.length}/{q.maxAttempts}
                          {q.requiredForCompletion ? ' · Required' : ' · Optional'}
                        </p>
                        {atts.length > 0 && <p className="mt-1 text-xs text-slate-700">Best score: {best.toFixed(2)}%</p>}
                      </div>
                      <span className={`rounded-full px-2 py-0.5 text-[11px] font-bold ${
                        passed ? 'bg-teal-100 text-teal-800' : atts.length > 0 ? 'bg-rose-100 text-rose-700' : 'bg-slate-100 text-slate-600'
                      }`}>
                        {passed ? 'PASSED' : atts.length > 0 ? 'NOT PASSED' : 'NOT STARTED'}
                      </span>
                    </div>
                    {!passed && atts.length < q.maxAttempts && (
                      <Link to={`/courses/${courseId}/quizzes/${q.id}/attempt`}
                        className="mt-3 inline-flex rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700">
                        {atts.length === 0 ? 'Start Quiz' : 'Retake Quiz'}
                      </Link>
                    )}
                  </div>
                );
              })
            )}
          </section>
        </div>

        {activeAssign && (
          <section className="space-y-4 rounded-2xl border border-indigo-200 bg-white p-6 shadow-xs">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-slate-900">{activeAssign.title}</h3>
              <button type="button" onClick={() => setActiveAssign(null)} className="text-xs font-semibold text-slate-600">Close</button>
            </div>
            <p className="whitespace-pre-wrap text-sm text-slate-700">{activeAssign.instructions}</p>
            {activeAssign.attachments.length > 0 && (
              <div className="flex flex-wrap gap-2">
                {activeAssign.attachments.map((att) => (
                  <button key={att.id} type="button" onClick={() => void assessmentApi.downloadFile(att.fileId, att.originalFilename)}
                    className="rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-indigo-700 hover:bg-slate-50">
                    Download {att.originalFilename}
                  </button>
                ))}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-3 border-t border-slate-100 pt-4">
              <textarea rows={4} value={textAnswer} onChange={(e) => setTextAnswer(e.target.value)}
                placeholder="Write your solution or explanation here..."
                className="w-full rounded-lg border border-slate-300 p-3 text-sm" />
              <div className="flex flex-wrap items-center gap-3 text-xs">
                <input type="file" multiple onChange={(e) => setFiles(Array.from(e.target.files || []))} />
                <span className="text-slate-500">Allowed: {activeAssign.allowedFormats}</span>
                <button type="submit" disabled={submitting}
                  className="ml-auto rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60">
                  {submitting ? 'Submitting...' : 'Submit Assignment'}
                </button>
              </div>
            </form>

            {mySubs.length > 0 && (
              <div className="space-y-2 border-t border-slate-100 pt-4">
                <h4 className="text-sm font-bold text-slate-900">My Submission History</h4>
                {mySubs.map((s) => (
                  <div key={s.id} className="rounded-lg bg-slate-50 p-3 text-xs">
                    <div className="flex justify-between">
                      <span className="font-semibold">Attempt #{s.attemptNumber} · {s.status}</span>
                      <span>{s.marks != null ? `${s.marks}/${s.maxMarks} (${s.percentage}%) — ${s.passed ? 'PASS' : 'FAIL'}` : 'Awaiting grade'}</span>
                    </div>
                    {s.feedback && <p className="mt-1 text-slate-700">Instructor Feedback: {s.feedback}</p>}
                  </div>
                ))}
              </div>
            )}
          </section>
        )}
      </div>
    </DashboardShell>
  );
}
