import { useEffect, useState } from 'react';
import { assessmentApi } from '../../api/assessmentApi';
import { extractApiError } from '../../api/httpClient';
import type {
  Assignment,
  AssignmentSubmission,
  QuestionType,
  Quiz,
  QuizAnalytics,
  ReviewPolicy,
} from '../../types/assessment';

interface Props {
  courseId: string;
}

export function CourseAssessmentsPanel({ courseId }: Props) {
  const [tab, setTab] = useState<'assignments' | 'quizzes'>('assignments');
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [quizzes, setQuizzes] = useState<Quiz[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // Assignment creation state
  const [aTitle, setATitle] = useState('');
  const [aDesc, setADesc] = useState('');
  const [aInstr, setAInstr] = useState('');
  const [aMax, setAMax] = useState('100');
  const [aPass, setAPass] = useState('60');
  const [aAttempts, setAAttempts] = useState('3');
  const [aRequired, setARequired] = useState(true);
  const [aLate, setALate] = useState(false);

  // Grading modal/drawer state
  const [selectedAssign, setSelectedAssign] = useState<Assignment | null>(null);
  const [submissions, setSubmissions] = useState<AssignmentSubmission[]>([]);
  const [gradeDrafts, setGradeDrafts] = useState<Record<string, { marks: string; feedback: string }>>({});

  // Quiz creation state
  const [qTitle, setQTitle] = useState('');
  const [qDesc, setQDesc] = useState('');
  const [qDuration, setQDuration] = useState('20');
  const [qPassPct, setQPassPct] = useState('70');
  const [qAttempts, setQAttempts] = useState('3');
  const [qRequired, setQRequired] = useState(true);
  const [qReviewPolicy, setQReviewPolicy] = useState<ReviewPolicy>('AFTER_SUBMISSION');

  // Question builder state
  const [activeQuiz, setActiveQuiz] = useState<Quiz | null>(null);
  const [quizAnalytics, setQuizAnalytics] = useState<QuizAnalytics | null>(null);
  const [quesText, setQuesText] = useState('');
  const [quesType, setQuesType] = useState<QuestionType>('SINGLE_CHOICE');
  const [quesMarks, setQuesMarks] = useState('10');
  const [quesExpl, setQuesExpl] = useState('');
  const [options, setOptions] = useState<{ optionText: string; correct: boolean }[]>([
    { optionText: '', correct: true },
    { optionText: '', correct: false },
  ]);

  const loadAll = async () => {
    setError(null);
    try {
      const [aList, qList] = await Promise.all([
        assessmentApi.listCourseAssignments(courseId),
        assessmentApi.listCourseQuizzes(courseId),
      ]);
      setAssignments(aList);
      setQuizzes(qList);
      if (activeQuiz) {
        const refreshed = qList.find((x) => x.id === activeQuiz.id) || null;
        setActiveQuiz(refreshed);
      }
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  useEffect(() => {
    void loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [courseId]);

  const handleCreateAssignment = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    try {
      await assessmentApi.createAssignment({
        courseId,
        title: aTitle,
        description: aDesc || undefined,
        instructions: aInstr,
        maxMarks: Number(aMax),
        passingMarks: Number(aPass),
        maxAttempts: Number(aAttempts),
        requiredForCompletion: aRequired,
        lateSubmissionAllowed: aLate,
      });
      setATitle('');
      setADesc('');
      setAInstr('');
      setNotice('Assignment created as DRAFT.');
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const openSubmissions = async (a: Assignment) => {
    setSelectedAssign(a);
    setError(null);
    try {
      const res = await assessmentApi.listSubmissions(a.id, { page: 0, size: 50 });
      setSubmissions(res.content);
      const drafts: Record<string, { marks: string; feedback: string }> = {};
      res.content.forEach((s) => {
        drafts[s.id] = { marks: s.marks != null ? String(s.marks) : '', feedback: s.feedback || '' };
      });
      setGradeDrafts(drafts);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleGrade = async (s: AssignmentSubmission) => {
    const d = gradeDrafts[s.id];
    if (!d || d.marks.trim() === '') return;
    setError(null);
    setNotice(null);
    try {
      await assessmentApi.gradeSubmission(s.id, Number(d.marks), d.feedback);
      setNotice(`Graded ${s.studentName}'s submission.`);
      if (selectedAssign) await openSubmissions(selectedAssign);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleRequestRevision = async (s: AssignmentSubmission) => {
    const d = gradeDrafts[s.id];
    const fb = d?.feedback?.trim() || 'Please revise and resubmit with complete code.';
    setError(null);
    try {
      await assessmentApi.requestRevision(s.id, fb);
      setNotice(`Requested revision from ${s.studentName}.`);
      if (selectedAssign) await openSubmissions(selectedAssign);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleCreateQuiz = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    try {
      const created = await assessmentApi.createQuiz({
        courseId,
        title: qTitle,
        description: qDesc || undefined,
        durationMinutes: Number(qDuration),
        passingPercentage: Number(qPassPct),
        maxAttempts: Number(qAttempts),
        requiredForCompletion: qRequired,
        reviewPolicy: qReviewPolicy,
      });
      setQTitle('');
      setQDesc('');
      setActiveQuiz(created);
      setNotice('Quiz created as DRAFT. Add questions below before publishing.');
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleAddQuestion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeQuiz) return;
    setError(null);
    setNotice(null);
    try {
      await assessmentApi.addQuestion(activeQuiz.id, {
        questionText: quesText,
        questionType: quesType,
        marks: Number(quesMarks),
        explanation: quesExpl || undefined,
        options: options.filter((o) => o.optionText.trim() !== ''),
      });
      setQuesText('');
      setQuesExpl('');
      setNotice('Question added to quiz.');
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const openQuizAnalytics = async (q: Quiz) => {
    setActiveQuiz(q);
    try {
      setQuizAnalytics(await assessmentApi.getQuizAnalytics(q.id));
    } catch {
      setQuizAnalytics(null);
    }
  };

  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Assessments (Assignments & Quizzes)</h2>
          <p className="text-xs text-slate-500">
            Required published assessments automatically synchronize with EnrollmentService for overall progress and completion.
          </p>
        </div>
        <div className="flex rounded-lg border border-slate-200 bg-slate-50 p-1 text-sm">
          <button
            type="button"
            onClick={() => setTab('assignments')}
            className={`rounded-md px-3 py-1.5 font-semibold ${tab === 'assignments' ? 'bg-white text-indigo-700 shadow-xs' : 'text-slate-600'}`}
          >
            Assignments ({assignments.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('quizzes')}
            className={`rounded-md px-3 py-1.5 font-semibold ${tab === 'quizzes' ? 'bg-white text-indigo-700 shadow-xs' : 'text-slate-600'}`}
          >
            Quizzes ({quizzes.length})
          </button>
        </div>
      </div>

      {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">{error}</div>}
      {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-3 py-2 text-xs text-teal-800">{notice}</div>}

      {tab === 'assignments' && (
        <div className="space-y-6">
          <form onSubmit={handleCreateAssignment} className="grid gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4 md:grid-cols-2">
            <input required value={aTitle} onChange={(e) => setATitle(e.target.value)} placeholder="Assignment title"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm" />
            <input value={aDesc} onChange={(e) => setADesc(e.target.value)} placeholder="Short description"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm" />
            <textarea required rows={2} value={aInstr} onChange={(e) => setAInstr(e.target.value)} placeholder="Detailed instructions..."
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm md:col-span-2" />
            <div className="flex flex-wrap gap-2">
              <label className="text-xs text-slate-600">Max Marks
                <input type="number" min="1" value={aMax} onChange={(e) => setAMax(e.target.value)} className="mt-1 block w-24 rounded-lg border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
              <label className="text-xs text-slate-600">Passing
                <input type="number" min="0" value={aPass} onChange={(e) => setAPass(e.target.value)} className="mt-1 block w-24 rounded-lg border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
              <label className="text-xs text-slate-600">Attempts
                <input type="number" min="1" value={aAttempts} onChange={(e) => setAAttempts(e.target.value)} className="mt-1 block w-20 rounded-lg border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
            </div>
            <div className="flex flex-wrap items-center gap-4 text-xs text-slate-700">
              <label className="flex items-center gap-1.5"><input type="checkbox" checked={aRequired} onChange={(e) => setARequired(e.target.checked)} /> Required</label>
              <label className="flex items-center gap-1.5"><input type="checkbox" checked={aLate} onChange={(e) => setALate(e.target.checked)} /> Allow late</label>
              <button type="submit" className="ml-auto rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
                Create Assignment
              </button>
            </div>
          </form>

          <div className="space-y-3">
            {assignments.length === 0 ? (
              <p className="text-sm text-slate-500">No assignments yet.</p>
            ) : (
              assignments.map((a) => (
                <div key={a.id} className="rounded-xl border border-slate-200 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="font-bold text-slate-900">{a.title}</h3>
                        <span className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${a.status === 'PUBLISHED' ? 'bg-teal-50 text-teal-700' : 'bg-slate-100 text-slate-600'}`}>{a.status}</span>
                        {a.requiredForCompletion && <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">Required</span>}
                      </div>
                      <p className="mt-1 text-xs text-slate-600">
                        Max {a.maxMarks} · Pass {a.passingMarks} · Submissions: {a.submissionCount} · Pending grading: {a.pendingGradingCount} · Passed: {a.passedCount}
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {a.status === 'DRAFT' && (
                        <button type="button" onClick={async () => { await assessmentApi.publishAssignment(a.id); setNotice(`Published "${a.title}".`); await loadAll(); }}
                          className="rounded-lg bg-teal-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-teal-700">Publish</button>
                      )}
                      <button type="button" onClick={() => void openSubmissions(a)}
                        className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50">
                        Submissions ({a.submissionCount})
                      </button>
                      {a.status === 'DRAFT' && a.submissionCount === 0 && (
                        <button type="button" onClick={async () => { await assessmentApi.deleteAssignment(a.id); await loadAll(); }}
                          className="rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50">Delete</button>
                      )}
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          {selectedAssign && (
            <div className="rounded-xl border border-indigo-200 bg-indigo-50/40 p-4 space-y-3">
              <div className="flex items-center justify-between">
                <h4 className="font-bold text-slate-900">Submissions — {selectedAssign.title}</h4>
                <button type="button" onClick={() => setSelectedAssign(null)} className="text-xs font-semibold text-slate-600 hover:text-slate-900">Close</button>
              </div>
              {submissions.length === 0 ? (
                <p className="text-xs text-slate-500">No student submissions yet.</p>
              ) : (
                submissions.map((s) => (
                  <div key={s.id} className="rounded-lg border border-slate-200 bg-white p-3 space-y-2 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-semibold text-slate-900">{s.studentName} · Attempt #{s.attemptNumber}</span>
                      <span className="rounded-full bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                        {s.status}{s.marks != null ? ` (${s.marks}/${s.maxMarks} — ${s.passed ? 'PASS' : 'FAIL'})` : ''}
                      </span>
                    </div>
                    {s.textAnswer && <p className="whitespace-pre-wrap rounded bg-slate-50 p-2 text-slate-700">{s.textAnswer}</p>}
                    {s.attachments.length > 0 && (
                      <div className="flex flex-wrap gap-2">
                        {s.attachments.map((att) => (
                          <button key={att.id} type="button" onClick={() => void assessmentApi.downloadFile(att.fileId, att.originalFilename)}
                            className="rounded border border-indigo-200 bg-indigo-50 px-2 py-1 font-medium text-indigo-700 hover:bg-indigo-100">
                            Download {att.originalFilename}
                          </button>
                        ))}
                      </div>
                    )}
                    <div className="flex flex-wrap items-center gap-2 pt-1">
                      <input type="number" step="0.5" min="0" max={selectedAssign.maxMarks}
                        placeholder={`Marks (0-${selectedAssign.maxMarks})`}
                        value={gradeDrafts[s.id]?.marks ?? ''}
                        onChange={(e) => setGradeDrafts((prev) => ({ ...prev, [s.id]: { marks: e.target.value, feedback: prev[s.id]?.feedback ?? '' } }))}
                        className="w-32 rounded border border-slate-300 px-2 py-1" />
                      <input type="text" placeholder="Feedback..."
                        value={gradeDrafts[s.id]?.feedback ?? ''}
                        onChange={(e) => setGradeDrafts((prev) => ({ ...prev, [s.id]: { marks: prev[s.id]?.marks ?? '', feedback: e.target.value } }))}
                        className="flex-1 rounded border border-slate-300 px-2 py-1" />
                      <button type="button" onClick={() => void handleGrade(s)} className="rounded bg-indigo-600 px-3 py-1 font-semibold text-white hover:bg-indigo-700">Save Grade</button>
                      <button type="button" onClick={() => void handleRequestRevision(s)} className="rounded border border-amber-300 bg-amber-50 px-3 py-1 font-semibold text-amber-800 hover:bg-amber-100">Request Revision</button>
                    </div>
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      )}

      {tab === 'quizzes' && (
        <div className="space-y-6">
          <form onSubmit={handleCreateQuiz} className="grid gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4 md:grid-cols-2">
            <input required value={qTitle} onChange={(e) => setQTitle(e.target.value)} placeholder="Quiz title"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm" />
            <input value={qDesc} onChange={(e) => setQDesc(e.target.value)} placeholder="Short description"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm" />
            <div className="flex flex-wrap gap-2">
              <label className="text-xs text-slate-600">Minutes
                <input type="number" min="1" value={qDuration} onChange={(e) => setQDuration(e.target.value)} className="mt-1 block w-20 rounded border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
              <label className="text-xs text-slate-600">Pass %
                <input type="number" min="0" max="100" value={qPassPct} onChange={(e) => setQPassPct(e.target.value)} className="mt-1 block w-20 rounded border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
              <label className="text-xs text-slate-600">Attempts
                <input type="number" min="1" value={qAttempts} onChange={(e) => setQAttempts(e.target.value)} className="mt-1 block w-20 rounded border border-slate-300 bg-white px-2 py-1 text-sm" />
              </label>
              <label className="text-xs text-slate-600">Review
                <select value={qReviewPolicy} onChange={(e) => setQReviewPolicy(e.target.value as ReviewPolicy)} className="mt-1 block rounded border border-slate-300 bg-white px-2 py-1 text-sm">
                  <option value="AFTER_SUBMISSION">After submission</option>
                  <option value="AFTER_PASS">After pass</option>
                  <option value="NONE">Hidden</option>
                </select>
              </label>
            </div>
            <div className="flex items-center gap-4 text-xs">
              <label className="flex items-center gap-1.5"><input type="checkbox" checked={qRequired} onChange={(e) => setQRequired(e.target.checked)} /> Required</label>
              <button type="submit" className="ml-auto rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">Create Quiz</button>
            </div>
          </form>

          <div className="space-y-3">
            {quizzes.map((q) => (
              <div key={q.id} className="rounded-xl border border-slate-200 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="font-bold text-slate-900">{q.title}</h3>
                      <span className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${q.status === 'PUBLISHED' ? 'bg-teal-50 text-teal-700' : 'bg-slate-100 text-slate-600'}`}>{q.status}</span>
                      {q.requiredForCompletion && <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">Required</span>}
                    </div>
                    <p className="mt-1 text-xs text-slate-600">
                      {q.questionCount} questions · {q.totalMarks} marks · {q.durationMinutes} min · Pass {q.passingPercentage}% · Max attempts: {q.maxAttempts} · v{q.currentVersionNumber}
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <button type="button" onClick={() => void openQuizAnalytics(q)} className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50">Manage / Analytics</button>
                    <button type="button" onClick={async () => {
                      try {
                        await assessmentApi.publishQuiz(q.id);
                        setNotice(`Published quiz "${q.title}".`);
                        await loadAll();
                      } catch (err) {
                        setError(extractApiError(err).message);
                      }
                    }} className="rounded-lg bg-teal-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-teal-700">
                      {q.status === 'PUBLISHED' ? 'Publish New Version' : 'Publish'}
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>

          {activeQuiz && (
            <div className="rounded-xl border border-indigo-200 bg-indigo-50/40 p-4 space-y-4">
              <div className="flex items-center justify-between">
                <h4 className="font-bold text-slate-900">Question Builder — {activeQuiz.title}</h4>
                <button type="button" onClick={() => setActiveQuiz(null)} className="text-xs font-semibold text-slate-600">Close</button>
              </div>
              {quizAnalytics && (
                <div className="grid grid-cols-2 gap-3 rounded-lg bg-white p-3 text-xs md:grid-cols-4">
                  <div><p className="text-slate-500">Attempts</p><p className="font-bold">{quizAnalytics.totalAttempts}</p></div>
                  <div><p className="text-slate-500">Students</p><p className="font-bold">{quizAnalytics.uniqueStudents}</p></div>
                  <div><p className="text-slate-500">Pass Rate</p><p className="font-bold">{quizAnalytics.passRatePercentage}%</p></div>
                  <div><p className="text-slate-500">Avg Score</p><p className="font-bold">{quizAnalytics.averageScorePercentage}%</p></div>
                </div>
              )}

              <form onSubmit={handleAddQuestion} className="space-y-3 rounded-lg bg-white p-4">
                <textarea required rows={2} value={quesText} onChange={(e) => setQuesText(e.target.value)} placeholder="Question text..."
                  className="w-full rounded border border-slate-300 px-3 py-2 text-sm" />
                <div className="flex flex-wrap gap-3 text-xs">
                  <select value={quesType} onChange={(e) => {
                    const t = e.target.value as QuestionType;
                    setQuesType(t);
                    if (t === 'TRUE_FALSE') setOptions([{ optionText: 'True', correct: true }, { optionText: 'False', correct: false }]);
                  }} className="rounded border border-slate-300 px-2 py-1.5">
                    <option value="SINGLE_CHOICE">Single Choice</option>
                    <option value="MULTIPLE_CHOICE">Multiple Choice</option>
                    <option value="TRUE_FALSE">True / False</option>
                  </select>
                  <input type="number" min="1" value={quesMarks} onChange={(e) => setQuesMarks(e.target.value)} className="w-20 rounded border border-slate-300 px-2 py-1.5" placeholder="Marks" />
                  <input value={quesExpl} onChange={(e) => setQuesExpl(e.target.value)} className="flex-1 rounded border border-slate-300 px-2 py-1.5" placeholder="Optional explanation" />
                </div>
                <div className="space-y-2">
                  {options.map((opt, idx) => (
                    <div key={idx} className="flex items-center gap-2 text-xs">
                      <input type={quesType === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'} name="correctOpt" checked={opt.correct}
                        onChange={() => setOptions((prev) => prev.map((o, i) => quesType === 'MULTIPLE_CHOICE'
                          ? (i === idx ? { ...o, correct: !o.correct } : o)
                          : { ...o, correct: i === idx }))} />
                      <input value={opt.optionText} onChange={(e) => setOptions((prev) => prev.map((o, i) => i === idx ? { ...o, optionText: e.target.value } : o))}
                        placeholder={`Option ${idx + 1}`} className="flex-1 rounded border border-slate-300 px-2 py-1" />
                      {options.length > 2 && quesType !== 'TRUE_FALSE' && (
                        <button type="button" onClick={() => setOptions((prev) => prev.filter((_, i) => i !== idx))} className="text-rose-600">Remove</button>
                      )}
                    </div>
                  ))}
                  {quesType !== 'TRUE_FALSE' && (
                    <button type="button" onClick={() => setOptions((prev) => [...prev, { optionText: '', correct: false }])} className="text-xs font-semibold text-indigo-600">
                      + Add option
                    </button>
                  )}
                </div>
                <button type="submit" className="rounded-lg bg-indigo-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700">Add Question</button>
              </form>

              <ol className="space-y-2 text-xs">
                {activeQuiz.questions.map((qq, idx) => (
                  <li key={qq.id} className="flex items-start justify-between rounded-lg bg-white p-3">
                    <div>
                      <p className="font-semibold text-slate-900">{idx + 1}. {qq.questionText} ({qq.questionType}, {qq.marks} pts)</p>
                      <p className="mt-1 text-slate-500">
                        {qq.options.map((o) => `${o.correct ? '✓ ' : ''}${o.optionText}`).join(' · ')}
                      </p>
                    </div>
                    <button type="button" onClick={async () => { await assessmentApi.deleteQuestion(qq.id); await loadAll(); }} className="text-rose-600 hover:underline">Delete</button>
                  </li>
                ))}
              </ol>
            </div>
          )}
        </div>
      )}
    </section>
  );
}
