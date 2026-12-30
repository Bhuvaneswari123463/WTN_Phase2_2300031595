import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  Award,
  BookOpen,
  CheckCircle2,
  ClipboardCheck,
  Clock,
  FileCheck2,
  TrendingUp,
} from 'lucide-react';
import {
  analyticsApi,
  downloadCsvReport,
  type CertificateAnalyticsResponse,
  type DateRangeParams,
  type StudentAssessmentAnalyticsResponse,
  type StudentEnrollmentAnalyticsResponse,
} from '../../api/analyticsApi';
import {
  AnalyticsBarChart,
  AnalyticsCard,
  AnalyticsDonutChart,
  AnalyticsLineChart,
  AnalyticsSkeleton,
  DateRangeFilter,
  ReportExportButton,
  type PresetKey,
} from '../../components/analytics/AnalyticsComponents';
import { DashboardShell } from '../../components/DashboardShell';
import { ErrorState, ProgressBar, StatCard, StatusBadge } from '../../components/ui/Primitives';

export function StudentAnalyticsPage() {
  const [dateState, setDateState] = useState<{ preset: PresetKey; range: DateRangeParams }>({
    preset: 'all',
    range: {},
  });
  const [enrollData, setEnrollData] = useState<StudentEnrollmentAnalyticsResponse | null>(null);
  const [assessData, setAssessData] = useState<StudentAssessmentAnalyticsResponse | null>(null);
  const [certData, setCertData] = useState<CertificateAnalyticsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [e, a, c] = await Promise.all([
        analyticsApi.studentEnrollments(dateState.range),
        analyticsApi.studentAssessments(dateState.range),
        analyticsApi.studentCertificates(dateState.range),
      ]);
      setEnrollData(e);
      setAssessData(a);
      setCertData(c);
    } catch {
      setError('Unable to load learning analytics right now. Please try again.');
    } finally {
      setLoading(false);
    }
  }, [dateState.range]);

  useEffect(() => {
    void load();
  }, [load]);

  const mergedActivity = useMemo(() => {
    const items: { type: string; courseId: string; title: string; detail: string; occurredAt: string | null }[] = [];
    for (const e of enrollData?.recentActivity ?? []) {
      items.push({ type: e.type, courseId: e.courseId, title: e.courseTitle, detail: e.description, occurredAt: e.occurredAt });
    }
    for (const a of assessData?.recentActivity ?? []) {
      items.push({ type: a.type, courseId: a.courseId, title: a.title, detail: a.detail, occurredAt: a.occurredAt });
    }
    for (const c of certData?.recentCertificates ?? []) {
      items.push({
        type: 'CERTIFICATE_ISSUED',
        courseId: c.courseId,
        title: c.courseTitle,
        detail: `Certificate ${c.certificateNumber} (${c.status})`,
        occurredAt: c.issuedAt,
      });
    }
    return items
      .sort((a, b) => (b.occurredAt ?? '').localeCompare(a.occurredAt ?? ''))
      .slice(0, 12);
  }, [enrollData, assessData, certData]);

  const courseBarData = (enrollData?.courseProgress ?? []).map((c) => ({
    name: c.courseTitle.length > 22 ? `${c.courseTitle.slice(0, 20)}...` : c.courseTitle,
    progress: Number(c.progressPercentage),
    lessons: Number(c.lessonProgressPercentage),
  }));

  const assignBarData = (assessData?.assignmentPerformance ?? []).map((a) => ({
    name: a.title.length > 18 ? `${a.title.slice(0, 16)}...` : a.title,
    score: Number(a.percentage),
  }));

  const quizLineData = (assessData?.quizPerformance ?? []).map((q, idx) => ({
    label: `${q.title.slice(0, 12)} #${q.attemptNumber || idx + 1}`,
    score: Number(q.percentage),
  }));

  const activityReqData = enrollData
    ? [
        { category: 'Lessons', Completed: enrollData.totalCompletedLessons, Remaining: Math.max(0, enrollData.totalRequiredLessons - enrollData.totalCompletedLessons) },
        { category: 'Assignments', Completed: enrollData.totalCompletedAssignments, Remaining: Math.max(0, enrollData.totalRequiredAssignments - enrollData.totalCompletedAssignments) },
        { category: 'Quizzes', Completed: enrollData.totalCompletedQuizzes, Remaining: Math.max(0, enrollData.totalRequiredQuizzes - enrollData.totalCompletedQuizzes) },
      ]
    : [];

  return (
    <DashboardShell title="My Learning Analytics">
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Progress & Performance Overview</h2>
            <p className="text-xs text-slate-500">
              All metrics are computed from your recorded enrollments, lessons, assignments, quizzes, and certificates.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <DateRangeFilter value={dateState} onChange={setDateState} />
            <ReportExportButton
              label="Enrollments CSV"
              onExport={() => downloadCsvReport('/enrollments/analytics/export/me', 'my-learning-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
            <ReportExportButton
              label="Assessments CSV"
              onExport={() => downloadCsvReport('/assessments/analytics/export/me', 'my-assessments-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
          </div>
        </div>

        {error && <ErrorState message={error} onRetry={load} />}

        {loading ? (
          <AnalyticsSkeleton />
        ) : (
          <>
            <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
              <StatCard label="Enrolled Courses" value={enrollData?.totalEnrolledCourses ?? 0} tone="indigo" icon={<BookOpen className="h-5 w-5" />} />
              <StatCard label="Active Courses" value={enrollData?.activeCourses ?? 0} tone="slate" icon={<Clock className="h-5 w-5" />} />
              <StatCard label="Completed Courses" value={enrollData?.completedCourses ?? 0} tone="emerald" icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard label="Avg Progress" value={`${Number(enrollData?.averageCourseProgress ?? 0).toFixed(1)}%`} tone="indigo" icon={<TrendingUp className="h-5 w-5" />} />
              <StatCard label="Pending Assignments" value={assessData?.pendingAssignments ?? 0} tone="amber" icon={<ClipboardCheck className="h-5 w-5" />} />
              <StatCard label="Passed Assignments" value={assessData?.passedAssignments ?? 0} sublabel={`Avg score ${Number(assessData?.averageAssignmentScore ?? 0).toFixed(1)}%`} tone="emerald" icon={<FileCheck2 className="h-5 w-5" />} />
              <StatCard label="Passed Quizzes" value={assessData?.passedQuizzes ?? 0} sublabel={`Avg score ${Number(assessData?.averageQuizScore ?? 0).toFixed(1)}%`} tone="emerald" icon={<Activity className="h-5 w-5" />} />
              <StatCard label="Earned Certificates" value={certData?.issuedCount ?? 0} tone="indigo" icon={<Award className="h-5 w-5" />} />
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <AnalyticsCard title="Course Progress Comparison" subtitle="Overall completion % vs lesson-only completion %">
                <AnalyticsBarChart
                  data={courseBarData}
                  xKey="name"
                  horizontal
                  unit="%"
                  bars={[
                    { key: 'progress', name: 'Overall %', color: '#4f46e5' },
                    { key: 'lessons', name: 'Lessons %', color: '#10b981' },
                  ]}
                  emptyMessage="Enroll in a course to track progress here."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Weekly Lesson Activity" subtitle="Recorded lesson completions by UTC date">
                <AnalyticsLineChart
                  data={enrollData?.weeklyActivity ?? []}
                  xKey="date"
                  lines={[{ key: 'lessonsCompleted', name: 'Lessons Completed', color: '#4f46e5' }]}
                  emptyMessage="Complete lessons to see your activity trend."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Course Status Distribution" subtitle="Breakdown of your enrolled courses">
                <AnalyticsDonutChart data={enrollData?.statusDistribution ?? []} emptyMessage="No enrollments in selected range." />
              </AnalyticsCard>

              <AnalyticsCard title="Required Activity Completion" subtitle="Lessons, assignments, and quizzes required for completion">
                <AnalyticsBarChart
                  data={activityReqData}
                  xKey="category"
                  bars={[
                    { key: 'Completed', name: 'Completed', color: '#10b981' },
                    { key: 'Remaining', name: 'Remaining', color: '#cbd5e1' },
                  ]}
                  emptyMessage="No required activities recorded yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Assignment Performance" subtitle="Recorded score percentage per submitted assignment">
                <AnalyticsBarChart
                  data={assignBarData}
                  xKey="name"
                  unit="%"
                  bars={[{ key: 'score', name: 'Score %', color: '#0ea5e9' }]}
                  emptyMessage="Submit an assignment to view score analytics."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Quiz Performance Trend" subtitle="Score % across completed quiz attempts">
                <AnalyticsLineChart
                  data={quizLineData}
                  xKey="label"
                  unit="%"
                  lines={[{ key: 'score', name: 'Quiz Score %', color: '#10b981' }]}
                  emptyMessage="Complete a quiz attempt to view performance trends."
                />
              </AnalyticsCard>
            </div>

            <AnalyticsCard title="Per-Course Required Activity Breakdown" subtitle="Lesson progress is shown separately from overall required course completion">
              {(enrollData?.courseProgress ?? []).length === 0 ? (
                <p className="text-sm text-slate-500">No enrollments found for the selected date range.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[680px] text-left text-xs">
                    <thead className="border-b border-slate-200 text-slate-500">
                      <tr>
                        <th className="py-2.5 pr-4 font-semibold">Course</th>
                        <th className="py-2.5 pr-4 font-semibold">Status</th>
                        <th className="py-2.5 pr-4 font-semibold">Lessons</th>
                        <th className="py-2.5 pr-4 font-semibold">Assignments</th>
                        <th className="py-2.5 pr-4 font-semibold">Quizzes</th>
                        <th className="py-2.5 font-semibold">Overall Progress</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {enrollData!.courseProgress.map((c) => (
                        <tr key={c.enrollmentId} className="hover:bg-slate-50">
                          <td className="py-3 pr-4">
                            <Link to={`/learn/${c.courseId}`} className="font-semibold text-indigo-600 hover:underline">
                              {c.courseTitle}
                            </Link>
                          </td>
                          <td className="py-3 pr-4"><StatusBadge status={c.status} /></td>
                          <td className="py-3 pr-4 tabular-nums">{c.completedLessons}/{c.totalLessons}</td>
                          <td className="py-3 pr-4 tabular-nums">{c.completedAssignments}/{c.totalAssignments}</td>
                          <td className="py-3 pr-4 tabular-nums">{c.completedQuizzes}/{c.totalQuizzes}</td>
                          <td className="py-3">
                            <div className="flex items-center gap-2">
                              <div className="w-28"><ProgressBar value={Number(c.progressPercentage)} /></div>
                              <span className="font-semibold tabular-nums">{Number(c.progressPercentage).toFixed(0)}%</span>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </AnalyticsCard>

            <AnalyticsCard title="Recent Learning Activity" subtitle="Latest recorded milestones across courses, assessments, and certificates">
              {mergedActivity.length === 0 ? (
                <p className="text-sm text-slate-500">No recent learning events recorded yet.</p>
              ) : (
                <ul className="divide-y divide-slate-100">
                  {mergedActivity.map((ev, idx) => (
                    <li key={`${ev.type}-${idx}`} className="flex flex-wrap items-center justify-between gap-2 py-2.5 text-xs">
                      <div className="min-w-0">
                        <span className="font-semibold text-slate-900">{ev.title}</span>
                        <span className="mx-1.5 text-slate-300">•</span>
                        <span className="text-slate-600">{ev.detail}</span>
                      </div>
                      <div className="flex items-center gap-3 shrink-0">
                        <span className="text-slate-400">
                          {ev.occurredAt ? new Date(ev.occurredAt).toLocaleString() : '—'}
                        </span>
                        <Link
                          to={ev.type === 'CERTIFICATE_ISSUED' ? '/student/certificates' : `/learn/${ev.courseId}`}
                          className="font-semibold text-indigo-600 hover:underline"
                        >
                          Open
                        </Link>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </AnalyticsCard>

            <p className="text-[11px] text-slate-400">
              Note: Watch time and study hours are not tracked in this release and are intentionally omitted rather than estimated.
            </p>
          </>
        )}
      </div>
    </DashboardShell>
  );
}
