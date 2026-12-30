import { useCallback, useEffect, useState } from 'react';
import {
  Award,
  BookOpen,
  CheckCircle2,
  ClipboardCheck,
  GraduationCap,
  ShieldAlert,
  Star,
  Users,
} from 'lucide-react';
import {
  analyticsApi,
  downloadCsvReport,
  type AdminAssessmentAnalyticsResponse,
  type AdminEnrollmentAnalyticsResponse,
  type CertificateAnalyticsResponse,
  type CourseAnalyticsResponse,
  type DateRangeParams,
  type UserAnalyticsResponse,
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
import { ErrorState, StatCard, StatusBadge } from '../../components/ui/Primitives';

export function AdminAnalyticsPage() {
  const [dateState, setDateState] = useState<{ preset: PresetKey; range: DateRangeParams }>({
    preset: 'all',
    range: {},
  });
  const [users, setUsers] = useState<UserAnalyticsResponse | null>(null);
  const [courses, setCourses] = useState<CourseAnalyticsResponse | null>(null);
  const [enrollments, setEnrollments] = useState<AdminEnrollmentAnalyticsResponse | null>(null);
  const [assessments, setAssessments] = useState<AdminAssessmentAnalyticsResponse | null>(null);
  const [certs, setCerts] = useState<CertificateAnalyticsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [u, c, e, a, cert] = await Promise.all([
        analyticsApi.adminUsers(dateState.range),
        analyticsApi.adminCourses(dateState.range),
        analyticsApi.adminEnrollments(dateState.range),
        analyticsApi.adminAssessments(dateState.range),
        analyticsApi.adminCertificates(dateState.range),
      ]);
      setUsers(u);
      setCourses(c);
      setEnrollments(e);
      setAssessments(a);
      setCerts(cert);
    } catch {
      setError('Unable to load platform analytics. Verify all microservices are running.');
    } finally {
      setLoading(false);
    }
  }, [dateState.range]);

  useEffect(() => {
    void load();
  }, [load]);

  const topCourseBarData = (enrollments?.topCourses ?? []).map((c) => ({
    name: c.courseTitle.length > 20 ? `${c.courseTitle.slice(0, 18)}...` : c.courseTitle,
    enrollments: c.totalEnrollments,
    completionRate: Number(c.completionRate),
  }));

  return (
    <DashboardShell title="Platform Analytics & Reports">
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <DateRangeFilter value={dateState} onChange={setDateState} />
          <div className="flex flex-wrap items-center gap-2">
            <ReportExportButton
              label="Users CSV"
              onExport={() => downloadCsvReport('/users/admin/analytics/export', 'platform-users-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
            <ReportExportButton
              label="Courses CSV"
              onExport={() => downloadCsvReport('/courses/admin/analytics/export', 'platform-courses-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
            <ReportExportButton
              label="Enrollments CSV"
              onExport={() => downloadCsvReport('/enrollments/analytics/export/admin', 'platform-enrollments-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
            <ReportExportButton
              label="Certificates CSV"
              onExport={() => downloadCsvReport('/certificates/analytics/export/admin', 'platform-certificates-analytics.csv', dateState.range as Record<string, string | undefined>)}
            />
          </div>
        </div>

        {error && <ErrorState message={error} onRetry={load} />}

        {loading ? (
          <AnalyticsSkeleton />
        ) : (
          <>
            <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
              <StatCard label="Total Users" value={users?.totalUsers ?? 0} sublabel={`${users?.studentsCount ?? 0} students · ${users?.instructorsCount ?? 0} instructors`} tone="indigo" icon={<Users className="h-5 w-5" />} />
              <StatCard label="Pending Approvals" value={users?.pendingInstructorApprovals ?? 0} sublabel="Instructors awaiting review" tone="amber" icon={<ShieldAlert className="h-5 w-5" />} />
              <StatCard label="Courses" value={courses?.totalCourses ?? 0} sublabel={`${courses?.publishedCourses ?? 0} published · ${courses?.draftCourses ?? 0} draft`} tone="indigo" icon={<BookOpen className="h-5 w-5" />} />
              <StatCard label="Enrollments" value={enrollments?.totalEnrollments ?? 0} sublabel={`${enrollments?.uniqueStudents ?? 0} unique learners`} tone="emerald" icon={<GraduationCap className="h-5 w-5" />} />
              <StatCard label="Completion Rate" value={`${Number(enrollments?.completionRate ?? 0).toFixed(1)}%`} sublabel="Cancelled excluded" tone="emerald" icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard label="Avg Rating" value={Number(courses?.averageRating ?? 0).toFixed(2)} sublabel={`${courses?.totalRatings ?? 0} rating(s)`} tone="amber" icon={<Star className="h-5 w-5" />} />
              <StatCard label="Pending Grading" value={assessments?.pendingGrading ?? 0} sublabel={`Quiz pass rate ${Number(assessments?.quizPassRate ?? 0).toFixed(1)}%`} tone="amber" icon={<ClipboardCheck className="h-5 w-5" />} />
              <StatCard label="Certificates" value={certs?.totalCertificates ?? 0} sublabel={`${certs?.issuedCount ?? 0} issued · ${certs?.revokedCount ?? 0} revoked`} tone="indigo" icon={<Award className="h-5 w-5" />} />
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <AnalyticsCard title="User Registration Growth" subtitle="Daily new account registrations (UTC)">
                <AnalyticsLineChart
                  data={users?.registrationTrend ?? []}
                  xKey="date"
                  lines={[{ key: 'count', name: 'New Users', color: '#4f46e5' }]}
                  emptyMessage="No registrations in selected range."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Enrollment & Completion Trends" subtitle="Daily enrollments and completions (UTC)">
                <AnalyticsLineChart
                  data={enrollments?.enrollmentTrend ?? []}
                  xKey="date"
                  lines={[
                    { key: 'enrollments', name: 'Enrollments', color: '#0ea5e9' },
                    { key: 'completions', name: 'Completions', color: '#10b981' },
                  ]}
                  emptyMessage="No enrollment activity in selected range."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Users by Role" subtitle="Platform account role breakdown">
                <AnalyticsDonutChart data={users?.roleDistribution ?? []} emptyMessage="No user accounts found." />
              </AnalyticsCard>

              <AnalyticsCard title="Account Status" subtitle="Active vs inactive platform accounts">
                <AnalyticsDonutChart data={users?.statusDistribution ?? []} emptyMessage="No account statuses found." />
              </AnalyticsCard>

              <AnalyticsCard title="Courses by Category" subtitle="Catalog distribution across subject categories">
                <AnalyticsBarChart
                  data={courses?.categoryDistribution ?? []}
                  xKey="label"
                  bars={[{ key: 'value', name: 'Courses', color: '#4f46e5' }]}
                  emptyMessage="No courses in selected range."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Course Publication Status" subtitle="Published, draft, and archived courses">
                <AnalyticsDonutChart data={courses?.statusDistribution ?? []} emptyMessage="No courses found." />
              </AnalyticsCard>

              <AnalyticsCard title="Certificate Issuance & Revocation" subtitle="Daily credential lifecycle events (UTC)">
                <AnalyticsLineChart
                  data={certs?.issuanceTrend ?? []}
                  xKey="date"
                  lines={[
                    { key: 'issued', name: 'Issued', color: '#10b981' },
                    { key: 'revoked', name: 'Revoked', color: '#ef4444' },
                  ]}
                  emptyMessage="No certificate events in selected range."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Top Courses by Enrollments" subtitle="Highest-enrollment courses in selected range">
                <AnalyticsBarChart
                  data={topCourseBarData}
                  xKey="name"
                  bars={[{ key: 'enrollments', name: 'Enrollments', color: '#0ea5e9' }]}
                  emptyMessage="No course enrollments yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Platform Rating Distribution" subtitle={`Sample size: ${enrollments?.totalReviews ?? 0} active review(s)`}>
                <AnalyticsBarChart
                  data={enrollments?.ratingDistribution ?? []}
                  xKey="label"
                  bars={[{ key: 'value', name: 'Reviews', color: '#f59e0b' }]}
                  emptyMessage="No ratings submitted yet."
                />
              </AnalyticsCard>

              <AnalyticsCard title="Assessment Submission Status" subtitle={`Assignments pass rate: ${Number(assessments?.assignmentPassRate ?? 0).toFixed(1)}%`}>
                <AnalyticsDonutChart data={assessments?.submissionStatusDistribution ?? []} emptyMessage="No submissions yet." />
              </AnalyticsCard>
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <AnalyticsCard title="Top-Rated Courses" subtitle="Ranked by average rating with sample counts">
                {(courses?.topRatedCourses ?? []).length === 0 ? (
                  <p className="text-xs text-slate-500">No rated courses yet.</p>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left text-xs">
                      <thead className="border-b border-slate-200 text-slate-500">
                        <tr>
                          <th className="py-2 pr-3 font-semibold">Course</th>
                          <th className="py-2 pr-3 font-semibold">Rating</th>
                          <th className="py-2 font-semibold">Sample Size</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {courses!.topRatedCourses.map((c) => (
                          <tr key={c.courseId}>
                            <td className="py-2.5 pr-3 font-semibold text-slate-900">{c.title}</td>
                            <td className="py-2.5 pr-3 tabular-nums">{Number(c.averageRating).toFixed(2)} ★</td>
                            <td className="py-2.5 tabular-nums text-slate-600">{c.ratingCount} review(s)</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </AnalyticsCard>

              <AnalyticsCard title="Recent Certificates" subtitle="Latest issued and revoked credentials">
                {(certs?.recentCertificates ?? []).length === 0 ? (
                  <p className="text-xs text-slate-500">No certificates issued yet.</p>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left text-xs">
                      <thead className="border-b border-slate-200 text-slate-500">
                        <tr>
                          <th className="py-2 pr-3 font-semibold">Number</th>
                          <th className="py-2 pr-3 font-semibold">Student</th>
                          <th className="py-2 font-semibold">Status</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {certs!.recentCertificates.map((c) => (
                          <tr key={c.id}>
                            <td className="py-2.5 pr-3 font-mono text-[11px] font-semibold text-slate-900">{c.certificateNumber}</td>
                            <td className="py-2.5 pr-3 text-slate-700">{c.studentName}</td>
                            <td className="py-2.5"><StatusBadge status={c.status} /></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </AnalyticsCard>
            </div>
          </>
        )}
      </div>
    </DashboardShell>
  );
}
