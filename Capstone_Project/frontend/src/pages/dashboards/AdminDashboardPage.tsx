import { useCallback, useEffect, useState } from 'react';
import { Award, BookOpen, ClipboardCheck, Users } from 'lucide-react';
import { authApi } from '../../api/authApi';
import { certificateApi, type AdminCertificateStats } from '../../api/certificateApi';
import { enrollmentApi } from '../../api/enrollmentApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';
import { StatCard } from '../../components/ui/Primitives';
import { useAuth } from '../../context/AuthContext';
import type { AccountStatus, AccountSummary, PageResponse, UserRole } from '../../types/auth';
import type { AdminEnrollmentStats } from '../../types/enrollment';

export function AdminDashboardPage() {
  const { user: currentAdmin } = useAuth();
  const [data, setData] = useState<PageResponse<AccountSummary> | null>(null);
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState<UserRole | ''>('');
  const [statusFilter, setStatusFilter] = useState<AccountStatus | ''>('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [enrStats, setEnrStats] = useState<AdminEnrollmentStats | null>(null);
  const [certStats, setCertStats] = useState<AdminCertificateStats | null>(null);

  useEffect(() => {
    void Promise.all([
      enrollmentApi.getAdminStatistics().then(setEnrStats).catch(() => null),
      certificateApi.adminStats().then(setCertStats).catch(() => null),
    ]);
  }, []);

  const loadAccounts = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await authApi.listAccounts({
        role: roleFilter,
        status: statusFilter,
        search,
        page,
        size: 10,
      });
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [roleFilter, statusFilter, search, page]);

  useEffect(() => {
    void loadAccounts();
  }, [loadAccounts]);

  const toggleStatus = async (account: AccountSummary) => {
    setBusyId(account.id);
    setError(null);
    try {
      const next: AccountStatus = account.status === 'ACTIVE' ? 'DEACTIVATED' : 'ACTIVE';
      await authApi.updateAccountStatus(account.id, next);
      await loadAccounts();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusyId(null);
    }
  };

  const toggleApproval = async (account: AccountSummary) => {
    setBusyId(account.id);
    setError(null);
    try {
      await authApi.updateInstructorApproval(account.id, !account.instructorApproved);
      await loadAccounts();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <DashboardShell title="Administrator Overview">
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Accounts" value={data?.totalElements ?? '—'} icon={<Users className="h-5 w-5" />} tone="indigo" />
          <StatCard label="Total Enrollments" value={enrStats?.totalEnrollments ?? '—'} sublabel={enrStats ? `${enrStats.activeEnrollments} active` : undefined} icon={<BookOpen className="h-5 w-5" />} tone="slate" />
          <StatCard label="Completed Courses" value={enrStats?.completedEnrollments ?? '—'} icon={<ClipboardCheck className="h-5 w-5" />} tone="emerald" />
          <StatCard label="Certificates Issued" value={certStats?.issuedCertificates ?? '—'} sublabel={certStats ? `${certStats.revokedCertificates} revoked` : undefined} icon={<Award className="h-5 w-5" />} tone="emerald" />
        </div>

        <div className="space-y-4">
        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div className="flex flex-wrap items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
          <input
            type="search"
            value={search}
            onChange={(e) => {
              setPage(0);
              setSearch(e.target.value);
            }}
            placeholder="Search by name or email..."
            className="min-w-[220px] flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
          />
          <select
            value={roleFilter}
            onChange={(e) => {
              setPage(0);
              setRoleFilter(e.target.value as UserRole | '');
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600"
          >
            <option value="">All roles</option>
            <option value="STUDENT">Student</option>
            <option value="INSTRUCTOR">Instructor</option>
            <option value="ADMIN">Admin</option>
          </select>
          <select
            value={statusFilter}
            onChange={(e) => {
              setPage(0);
              setStatusFilter(e.target.value as AccountStatus | '');
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600"
          >
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="DEACTIVATED">Deactivated</option>
          </select>
        </div>

        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-600">
                <tr>
                  <th className="px-4 py-3">User</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Instructor Approval</th>
                  <th className="px-4 py-3">Profile Sync</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                      Loading accounts...
                    </td>
                  </tr>
                ) : !data || data.content.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                      No matching accounts found.
                    </td>
                  </tr>
                ) : (
                  data.content.map((account) => {
                    const isSelf = account.id === currentAdmin?.id;
                    const busy = busyId === account.id;
                    return (
                      <tr key={account.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3">
                          <p className="font-medium text-slate-900">{account.fullName}</p>
                          <p className="text-xs text-slate-500">{account.email}</p>
                        </td>
                        <td className="px-4 py-3 font-medium text-slate-700">{account.role}</td>
                        <td className="px-4 py-3">
                          <span
                            className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                              account.status === 'ACTIVE'
                                ? 'bg-teal-50 text-teal-700'
                                : 'bg-rose-50 text-rose-700'
                            }`}
                          >
                            {account.status}
                          </span>
                        </td>
                        <td className="px-4 py-3">
                          {account.role === 'INSTRUCTOR' ? (
                            <span
                              className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                                account.instructorApproved
                                  ? 'bg-indigo-50 text-indigo-700'
                                  : 'bg-amber-50 text-amber-800'
                              }`}
                            >
                              {account.instructorApproved ? 'Approved' : 'Pending'}
                            </span>
                          ) : (
                            <span className="text-xs text-slate-400">N/A</span>
                          )}
                        </td>
                        <td className="px-4 py-3 text-xs">
                          <span className={account.profileProvisioned ? 'text-teal-700' : 'text-amber-700'}>
                            {account.profileProvisioned ? 'Synced' : 'Pending'}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-right">
                          <div className="flex justify-end gap-2">
                            {account.role === 'INSTRUCTOR' && (
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => void toggleApproval(account)}
                                className="rounded-md border border-indigo-200 bg-indigo-50 px-2.5 py-1 text-xs font-semibold text-indigo-700 transition hover:bg-indigo-100 disabled:opacity-50"
                              >
                                {account.instructorApproved ? 'Revoke' : 'Approve'}
                              </button>
                            )}
                            <button
                              type="button"
                              disabled={busy || isSelf}
                              onClick={() => void toggleStatus(account)}
                              className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 transition hover:bg-slate-100 disabled:opacity-50"
                            >
                              {account.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>

          {data && data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-xs text-slate-600">
              <span>
                Page {data.page + 1} of {data.totalPages} ({data.totalElements} accounts)
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={data.first}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="rounded border border-slate-300 px-2.5 py-1 font-medium disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={data.last}
                  onClick={() => setPage((p) => p + 1)}
                  className="rounded border border-slate-300 px-2.5 py-1 font-medium disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
      </div>
    </DashboardShell>
  );
}
