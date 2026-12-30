import { useCallback, useEffect, useState } from 'react';
import { extractApiError } from '../../api/httpClient';
import { userApi } from '../../api/userApi';
import { DashboardShell } from '../../components/DashboardShell';
import { useAuth } from '../../context/AuthContext';
import type { AccountStatus, UserRole } from '../../types/auth';
import type { AdminUserPage, ApprovalStatus, UserProfile } from '../../types/user';

export function AdminUsersPage() {
  const { user: currentAdmin } = useAuth();
  const [data, setData] = useState<AdminUserPage | null>(null);
  const [search, setSearch] = useState('');
  const [role, setRole] = useState<UserRole | ''>('');
  const [status, setStatus] = useState<AccountStatus | ''>('');
  const [approvalStatus, setApprovalStatus] = useState<ApprovalStatus | ''>('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [selectedUser, setSelectedUser] = useState<UserProfile | null>(null);
  const [rejectTarget, setRejectTarget] = useState<UserProfile | null>(null);
  const [reviewNote, setReviewNote] = useState('');

  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await userApi.listAdminUsers({ role, status, approvalStatus, search, page, size: 10 });
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [role, status, approvalStatus, search, page]);

  useEffect(() => {
    void loadUsers();
  }, [loadUsers]);

  const handleToggleStatus = async (u: UserProfile) => {
    setBusyId(u.userId);
    setError(null);
    setNotice(null);
    try {
      const next: AccountStatus = u.accountStatus === 'ACTIVE' ? 'DEACTIVATED' : 'ACTIVE';
      await userApi.updateStatus(u.userId, next);
      setNotice(`Account for ${u.fullName} set to ${next}.`);
      await loadUsers();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusyId(null);
    }
  };

  const handleApprove = async (u: UserProfile) => {
    setBusyId(u.userId);
    setError(null);
    setNotice(null);
    try {
      await userApi.updateApproval(u.userId, 'APPROVED');
      setNotice(`${u.fullName} approved to publish courses.`);
      await loadUsers();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusyId(null);
    }
  };

  const handleRejectSubmit = async () => {
    if (!rejectTarget) return;
    setBusyId(rejectTarget.userId);
    setError(null);
    setNotice(null);
    try {
      await userApi.updateApproval(rejectTarget.userId, 'REJECTED', reviewNote);
      setNotice(`Instructor application for ${rejectTarget.fullName} rejected.`);
      setRejectTarget(null);
      setReviewNote('');
      await loadUsers();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setBusyId(null);
    }
  };

  const openDetails = async (userId: string) => {
    setError(null);
    try {
      setSelectedUser(await userApi.getAdminUser(userId));
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  return (
    <DashboardShell title="User Management & Instructor Approvals">
      <div className="space-y-4">
        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}
        {notice && (
          <div role="status" className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">
            {notice}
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
            value={role}
            onChange={(e) => {
              setPage(0);
              setRole(e.target.value as UserRole | '');
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none"
          >
            <option value="">All roles</option>
            <option value="STUDENT">Student</option>
            <option value="INSTRUCTOR">Instructor</option>
            <option value="ADMIN">Admin</option>
          </select>
          <select
            value={status}
            onChange={(e) => {
              setPage(0);
              setStatus(e.target.value as AccountStatus | '');
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none"
          >
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="DEACTIVATED">Deactivated</option>
          </select>
          <select
            value={approvalStatus}
            onChange={(e) => {
              setPage(0);
              setApprovalStatus(e.target.value as ApprovalStatus | '');
            }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none"
          >
            <option value="">All approvals</option>
            <option value="PENDING">Pending Approval</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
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
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {loading ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-10 text-center text-slate-500">
                      Loading users...
                    </td>
                  </tr>
                ) : !data || data.content.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-10 text-center text-slate-500">
                      No matching user profiles found.
                    </td>
                  </tr>
                ) : (
                  data.content.map((u) => {
                    const busy = busyId === u.userId;
                    const isSelf = u.userId === currentAdmin?.id;
                    const approval = u.instructorProfile?.approvalStatus;
                    return (
                      <tr key={u.userId} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3">
                          <button
                            type="button"
                            onClick={() => void openDetails(u.userId)}
                            className="text-left hover:underline"
                          >
                            <p className="font-semibold text-slate-900">{u.fullName}</p>
                            <p className="text-xs text-slate-500">{u.email}</p>
                          </button>
                        </td>
                        <td className="px-4 py-3 font-medium text-slate-700">{u.role}</td>
                        <td className="px-4 py-3">
                          <span
                            className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                              u.accountStatus === 'ACTIVE'
                                ? 'bg-teal-50 text-teal-700'
                                : 'bg-rose-50 text-rose-700'
                            }`}
                          >
                            {u.accountStatus}
                          </span>
                        </td>
                        <td className="px-4 py-3">
                          {u.role === 'INSTRUCTOR' ? (
                            <span
                              className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                                approval === 'APPROVED'
                                  ? 'bg-indigo-50 text-indigo-700'
                                  : approval === 'REJECTED'
                                    ? 'bg-rose-50 text-rose-700'
                                    : 'bg-amber-50 text-amber-800'
                              }`}
                            >
                              {approval ?? 'PENDING'}
                            </span>
                          ) : (
                            <span className="text-xs text-slate-400">N/A</span>
                          )}
                        </td>
                        <td className="px-4 py-3 text-right">
                          <div className="flex justify-end gap-2">
                            {u.role === 'INSTRUCTOR' && (
                              <>
                                {approval !== 'APPROVED' && (
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => void handleApprove(u)}
                                    className="rounded-md border border-teal-200 bg-teal-50 px-2.5 py-1 text-xs font-semibold text-teal-700 hover:bg-teal-100 disabled:opacity-50"
                                  >
                                    Approve
                                  </button>
                                )}
                                {approval !== 'REJECTED' && (
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => {
                                      setRejectTarget(u);
                                      setReviewNote(u.instructorProfile?.reviewNote || '');
                                    }}
                                    className="rounded-md border border-amber-200 bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800 hover:bg-amber-100 disabled:opacity-50"
                                  >
                                    Reject
                                  </button>
                                )}
                              </>
                            )}
                            <button
                              type="button"
                              disabled={busy || isSelf}
                              onClick={() => void handleToggleStatus(u)}
                              className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-100 disabled:opacity-50"
                            >
                              {u.accountStatus === 'ACTIVE' ? 'Deactivate' : 'Activate'}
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
                Page {data.page + 1} of {data.totalPages} ({data.totalElements} users)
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

      {selectedUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-start justify-between">
              <div>
                <h2 className="text-lg font-bold text-slate-900">{selectedUser.fullName}</h2>
                <p className="text-xs text-slate-500">{selectedUser.email}</p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedUser(null)}
                className="text-sm font-semibold text-slate-500 hover:text-slate-800"
              >
                Close
              </button>
            </div>
            <dl className="mt-4 space-y-2 text-sm">
              <div className="flex justify-between">
                <dt className="text-slate-500">Role</dt>
                <dd className="font-medium text-slate-900">{selectedUser.role}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Status</dt>
                <dd className="font-medium text-slate-900">{selectedUser.accountStatus}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Phone</dt>
                <dd className="text-slate-900">{selectedUser.phoneNumber || '—'}</dd>
              </div>
              {selectedUser.studentProfile && (
                <>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Education</dt>
                    <dd className="text-slate-900">{selectedUser.studentProfile.education || '—'}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Interests</dt>
                    <dd className="text-slate-900">{selectedUser.studentProfile.interests || '—'}</dd>
                  </div>
                </>
              )}
              {selectedUser.instructorProfile && (
                <>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Expertise</dt>
                    <dd className="text-slate-900">{selectedUser.instructorProfile.expertise || '—'}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Qualification</dt>
                    <dd className="text-slate-900">{selectedUser.instructorProfile.qualification || '—'}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Experience</dt>
                    <dd className="text-slate-900">
                      {selectedUser.instructorProfile.yearsOfExperience != null
                        ? `${selectedUser.instructorProfile.yearsOfExperience} yrs`
                        : '—'}
                    </dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Approval</dt>
                    <dd className="font-semibold text-slate-900">
                      {selectedUser.instructorProfile.approvalStatus}
                    </dd>
                  </div>
                </>
              )}
            </dl>
          </div>
        </div>
      )}

      {rejectTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h2 className="text-lg font-bold text-slate-900">Reject instructor application</h2>
            <p className="mt-1 text-sm text-slate-600">
              Provide an optional review note for {rejectTarget.fullName}.
            </p>
            <textarea
              rows={3}
              value={reviewNote}
              onChange={(e) => setReviewNote(e.target.value)}
              placeholder="Reason or requested documentation..."
              className="mt-4 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600"
            />
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setRejectTarget(null)}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={busyId === rejectTarget.userId}
                onClick={() => void handleRejectSubmit()}
                className="rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-700 disabled:opacity-60"
              >
                Confirm rejection
              </button>
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
