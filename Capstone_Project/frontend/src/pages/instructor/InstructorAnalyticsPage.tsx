import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  BookOpen,
  CheckCircle2,
  ClipboardList,
  Search,
  Star,
  TrendingUp,
  UserCheck,
  Users,
} from 'lucide-react';
import {
  analyticsApi,
  downloadCsvReport,
  type CourseAnalyticsResponse,
  type DateRangeParams,
  type InstructorAssessmentAnalyticsResponse,
  type InstructorEnrollmentAnalyticsResponse,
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

export function InstructorAnalyticsPage() {
  const [dateState, setDateState] = useState<{ preset: PresetKey; range: DateRangeParams }>({
    preset: 'all',
    range: {},
  });
  const [selectedCourseId, setSelectedCourseId] = useState<string>('');
  const [courseData, setCourseData] = useState<CourseAnalyticsResponse | null>(null);
  const [enrollData, setEnrollData] = useState<InstructorEnrollmentAnalyticsResponse | null>(null);
  const [assessData, setAssessData] = useState<InstructorAssessmentAnalyticsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [studentQuery, setStudentQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState<'progress_desc' | 'progress_asc' | 'name'>('progress_desc');

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [c, e, a] = await Promise.all([
        analyticsApi.instructorCourses(dateState.range),
        analyticsApi.instructorEnrollments(dateState.range, selectedCourseId || undefined),
        analyticsApi.instructorAssessments(dateState.range, selectedCourseId || undefined),
      ]);
      setCourseData(c);
      setEnrollData(e);
      setAssessData(a);
    } catch {
      setError('Unable to load instructor analytics. Please try again.');
    } finally {
      setLoading(false);
    }
  }, [dateState.range, selectedCourseId]);

  useEffect(() => {
    void load();
  }, [load]);

  const filteredStudents = useMemo(() => {
    const q = studentQuery.trim().toLowerCase();
    const list = (enrollData?.studentPerformance ?? []).filter((r) => {
      if (statusFilter !== 'ALL' && r.status !== statusFilter) return false;
      if (q && !r.studentName.toLowerCase().includes(q) && !r.courseTitle.toLowerCase().includes(q)) return false;
      return true;
    });
    return [...list].sort((a, b) => {
      if (sortBy === 'progress_asc') return Number(a.overallProgressPercentage) - Number(b.overallProgressPercentage);
      if (sortBy === 'name') return a.studentName.localeCompare(b.studentName);
      return Number(b.overallProgressPercentage) - Number(a.overallProgressPercentage);
    });
  }, [enrollData, studentQuery, statusFilter, sortBy]);

  const courseBarData = (enrollData?.byCourse ?? []).map((c) => ({
    name: c.courseTitle.length > 20 ? `${c.courseTitle.slice(0, 18)}...` : c.courseTitle,
    enrollments: c.totalEnrollments,
    completionRate: Number(c.completionRate),
  }));

  const quizCompData = (assessData?.quizComparison ?? []).map((q) => ({
    name: q.title.length > 18 ? `${q.title.slice(0, 16)}...` : q.title,
    avgScore: Number(q.averagePercentage),
    passRate: Number(q.passRate),
  }));

  return (
    <DashboardShell title="Instructor Analytics">
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-3">
            <select
              aria-label="Filter by owned course"
              value={selectedCourseId}
              onChange={(e) => setSelectedCourseId(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 shadow-xs"
            >
              <option value="">All My Courses</option>
              {(courseData?.courses ?? []).map((c) => (
                <option key={c.courseId} value={c.courseId}>
                  {c.title}
                </option>
              ))}
            </select>
            <DateRangeFilter value={dateState} onChange={setDateState} />
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <ReportExportButton
              label="Students CSV"
              onExport={() =>
                downloadCsvReport('/enrollments/analytics/export/instructor', 'instructor-students-analytics.csv', {
                  ...dateState.range,
                  courseId: selectedCourseId || undefined,
                })
              }
            />
            <ReportExportButton
              label="Quizzes CSV"
              onExport={() =>
                downloadCsvReport('/assessments/analytics/export/instructor', 'instructor-quizzes-analytics.csv', {
                  ...dateState.range,
                  courseId: selectedCourseId || undefined,
                })
              }
            />
          </div>
        </div>

        {error && <ErrorState message={error} onRetry={load} />}

        {loading ? (
          <AnalyticsSkeleton />
        ) : (
          <>
            <div className="grid grid-cols-2 gap-4 lg:grid-cols-5">
              <StatCard label="Owned Courses" value={courseData?.totalCourses ?? 0} sublabel={`${courseData?.publishedCourses ?? 0} published · ${courseData?.draftCourses ?? 0} draft`} tone="indigo" icon={<BookOpen className="h-5 w-5" />} />
              <StatCard label="Unique Students" value={enrollData?.uniqueStudents ?? 0} sublabel={`${enrollData?.totalEnrollments ?? 0} total enrollments`} tone="indigo" icon={<Users className="h-5 w-5" />} />
              <StatCard label="Completion Rate" value={`${Number(enrollData?.completionRate ?? 0).toFixed(1)}%`} sublabel="Cancelled excluded" tone="emerald" icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard label="Pending Grading" value={assessData?.pendingGrading ?? 0} sublabel={`${assessData?.totalSubmissions ?? 0} submissions`} tone="amber" icon={<ClipboardList className="h-5 w-5" />} />
              <StatCard label="Avg Rating" value={Number(enrollData?.averageRating ?? 0).toFixed(2)} sublabel={`${enrollData?.totalReviews ?? 0} reviews`} tone="emerald" icon={<Star className="h-5 w-5" />} />
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <AnalyticsCard title="Enrollment & Completion Trend" subtitle="Daily enrollments and completions (UTC)">
                <AnalyticsLineChart
                  data={enrollData?.enrollmentTrend ?? []}
                  xKey="date"
                  lines={[
                    { key: 'enrollments', name: 'Enrollments', color: '#4f46e5' },
                    { key: 'completions', name: 'Completions', color: '#10b981' },
                  ]}
                  emptyMessage="No enrollments in selected range."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Enrollments by Course" subtitle="Total enrollments per owned course">
                <AnalyticsBarChart
                  data={courseBarData}
                  xKey="name"
                  bars={[{ key: 'enrollments', name: 'Enrollments', color: '#4f46e5' }]}
                  emptyMessage="No course enrollment records yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Course Completion Rate" subtitle={enrollData?.completionRateFormula}>
                <AnalyticsBarChart
                  data={courseBarData}
                  xKey="name"
                  unit="%"
                  bars={[{ key: 'completionRate', name: 'Completion %', color: '#10b981' }]}
                  emptyMessage="No active/completed enrollments yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Assignment Submission Status" subtitle="Distribution across submission states">
                <AnalyticsDonutChart data={assessData?.submissionStatusDistribution ?? []} emptyMessage="No assignment submissions yet." />
              </AnalyticsCard>

              <AnalyticsCard title="Quiz Performance Comparison" subtitle="Average score % and pass rate % by quiz">
                <AnalyticsBarChart
                  data={quizCompData}
                  xKey="name"
                  unit="%"
                  bars={[
                    { key: 'avgScore', name: 'Avg Score %', color: '#0ea5e9' },
                    { key: 'passRate', name: 'Pass Rate %', color: '#10b981' },
                  ]}
                  emptyMessage="No quiz attempts recorded yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Student Progress Distribution" subtitle="Active and completed learners by progress band">
                <AnalyticsBarChart
                  data={enrollData?.progressDistribution ?? []}
                  xKey="label"
                  bars={[{ key: 'value', name: 'Learners', color: '#6366f1' }]}
                  emptyMessage="No learner progress records yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Course Rating Distribution" subtitle={`Based on ${enrollData?.totalReviews ?? 0} verified learner review(s)`}>
                <AnalyticsBarChart
                  data={enrollData?.ratingDistribution ?? []}
                  xKey="label"
                  bars={[{ key: 'value', name: 'Reviews', color: '#f59e0b' }]}
                  emptyMessage="No course reviews recorded yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Course Publication Status" subtitle="Status breakdown of your owned courses">
                <AnalyticsDonutChart data={courseData?.statusDistribution ?? []} emptyMessage="No courses created yet." />
              </AnalyticsCard>
            </div>

            <AnalyticsCard
              title="Students Requiring Attention"
              subtitle="Transparent rule: Active learners with overall progress < 50% or no activity in over 7 days"
              action={<AlertTriangle className="h-4 w-4 text-amber-500" aria-hidden="true" />}
            >
              {(enrollData?.studentsRequiringAttention ?? []).length === 0 ? (
                <div className="flex items-center gap-2 text-xs text-emerald-700">
                  <UserCheck className="h-4 w-4" aria-hidden="true" />
                  All active learners are progressing normally.
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[600px] text-left text-xs">
                    <thead className="border-b border-slate-200 text-slate-500">
                      <tr>
                        <th className="py-2 pr-4 font-semibold">Student</th>
                        <th className="py-2 pr-4 font-semibold">Course</th>
                        <th className="py-2 pr-4 font-semibold">Progress</th>
                        <th className="py-2 font-semibold">Reason Flagged</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {enrollData!.studentsRequiringAttention.map((s) => (
                        <tr key={s.enrollmentId}>
                          <td className="py-2.5 pr-4 font-semibold text-slate-900">{s.studentName}</td>
                          <td className="py-2.5 pr-4 text-slate-600">{s.courseTitle}</td>
                          <td className="py-2.5 pr-4 tabular-nums font-semibold text-amber-700">{Number(s.progressPercentage).toFixed(0)}%</td>
                          <td className="py-2.5 text-slate-600">{s.reason}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </AnalyticsCard>

            <AnalyticsCard
              title="Student Performance Table"
              subtitle="Search, filter, and sort learner completion across owned courses"
              action={
                <div className="flex flex-wrap items-center gap-2">
                  <div className="relative">
                    <Search className="pointer-events-none absolute left-2.5 top-2 h-3.5 w-3.5 text-slate-400" />
                    <input
                      type="search"
                      value={studentQuery}
                      onChange={(e) => setStudentQuery(e.target.value)}
                      placeholder="Search student..."
                      className="rounded-lg border border-slate-200 bg-white pl-8 pr-3 py-1.5 text-xs"
                    />
                  </div>
                  <select
                    value={statusFilter}
                    onChange={(e) => setStatusFilter(e.target.value)}
                    aria-label="Filter by status"
                    className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs"
                  >
                    <option value="ALL">All statuses</option>
                    <option value="ACTIVE">Active</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="CANCELLED">Cancelled</option>
                  </select>
                  <select
                    value={sortBy}
                    onChange={(e) => setSortBy(e.target.value as 'progress_desc' | 'progress_asc' | 'name')}
                    aria-label="Sort students"
                    className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs"
                  >
                    <option value="progress_desc">Progress (High-Low)</option>
                    <option value="progress_asc">Progress (Low-High)</option>
                    <option value="name">Name (A-Z)</option>
                  </select>
                </div>
              }
            >
              {filteredStudents.length === 0 ? (
                <p className="text-xs text-slate-500">No learner records match your current filter.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[740px] text-left text-xs">
                    <thead className="border-b border-slate-200 text-slate-500">
                      <tr>
                        <th className="py-2 pr-4 font-semibold">Student</th>
                        <th className="py-2 pr-4 font-semibold">Course</th>
                        <th className="py-2 pr-4 font-semibold">Enrolled</th>
                        <th className="py-2 pr-4 font-semibold">Lessons</th>
                        <th className="py-2 pr-4 font-semibold">Assignments</th>
                        <th className="py-2 pr-4 font-semibold">Quizzes</th>
                        <th className="py-2 pr-4 font-semibold">Overall</th>
                        <th className="py-2 font-semibold">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {filteredStudents.map((r) => (
                        <tr key={r.enrollmentId} className="hover:bg-slate-50">
                          <td className="py-2.5 pr-4 font-semibold text-slate-900">{r.studentName}</td>
                          <td className="py-2.5 pr-4 text-slate-600">{r.courseTitle}</td>
                          <td className="py-2.5 pr-4 text-slate-500">{r.enrolledAt ? new Date(r.enrolledAt).toLocaleDateString() : '—'}</td>
                          <td className="py-2.5 pr-4 tabular-nums">{r.completedLessons}/{r.totalLessons}</td>
                          <td className="py-2.5 pr-4 tabular-nums">{r.completedAssignments}/{r.totalAssignments}</td>
                          <td className="py-2.5 pr-4 tabular-nums">{r.completedQuizzes}/{r.totalQuizzes}</td>
                          <td className="py-2.5 pr-4">
                            <div className="flex items-center gap-2">
                              <div className="w-20"><ProgressBar value={Number(r.overallProgressPercentage)} /></div>
                              <span className="tabular-nums font-semibold">{Number(r.overallProgressPercentage).toFixed(0)}%</span>
                            </div>
                          </td>
                          <td className="py-2.5"><StatusBadge status={r.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </AnalyticsCard>
            <div className="flex items-center gap-2 text-[11px] text-slate-400">
              <TrendingUp className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Completion Rate Formula: {enrollData?.completionRateFormula}.</span>
            </div>
          </>
        )}
      </div>
    </DashboardShell>
  );
}
