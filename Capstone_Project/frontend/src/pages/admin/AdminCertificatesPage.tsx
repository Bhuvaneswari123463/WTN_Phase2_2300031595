import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  certificateApi,
  type AdminCertificateStats,
  type CertificateRecord,
  type CertificateStatus,
} from '../../api/certificateApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';

export function AdminCertificatesPage() {
  const [items, setItems] = useState<CertificateRecord[]>([]);
  const [stats, setStats] = useState<AdminCertificateStats | null>(null);
  const [status, setStatus] = useState<CertificateStatus | ''>('');
  const [q, setQ] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [revoking, setRevoking] = useState<CertificateRecord | null>(null);
  const [reason, setReason] = useState('');

  const load = async () => {
    setError(null);
    try {
      const [list, st] = await Promise.all([
        certificateApi.adminList({ status, q, page: 0, size: 50 }),
        certificateApi.adminStats(),
      ]);
      setItems(list.content);
      setStats(st);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  useEffect(() => {
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [status]);

  const handleRevoke = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!revoking || !reason.trim()) return;
    setError(null);
    try {
      await certificateApi.revoke(revoking.id, reason.trim());
      setNotice(`Revoked certificate ${revoking.certificateNumber}.`);
      setRevoking(null);
      setReason('');
      await load();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  return (
    <DashboardShell title="Certificate Management">
      <div className="space-y-6">
        {stats && (
          <div className="grid gap-4 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-5"><p className="text-xs text-slate-500">Total Certificates</p><p className="mt-1 text-2xl font-extrabold">{stats.totalCertificates}</p></div>
            <div className="rounded-2xl border border-teal-200 bg-teal-50 p-5"><p className="text-xs text-teal-700">Valid / Issued</p><p className="mt-1 text-2xl font-extrabold text-teal-900">{stats.issuedCertificates}</p></div>
            <div className="rounded-2xl border border-rose-200 bg-rose-50 p-5"><p className="text-xs text-rose-700">Revoked</p><p className="mt-1 text-2xl font-extrabold text-rose-900">{stats.revokedCertificates}</p></div>
          </div>
        )}

        <form onSubmit={(e) => { e.preventDefault(); void load(); }} className="flex flex-wrap gap-3 rounded-2xl border border-slate-200 bg-white p-4">
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search student, course, number, or code..."
            className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <select value={status} onChange={(e) => setStatus(e.target.value as CertificateStatus | '')}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="">All statuses</option>
            <option value="ISSUED">Issued</option>
            <option value="REVOKED">Revoked</option>
          </select>
          <button type="submit" className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white">Filter</button>
        </form>

        {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}
        {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">{notice}</div>}

        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">Certificate #</th>
                <th className="px-4 py-3">Student</th>
                <th className="px-4 py-3">Course</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Issued</th>
                <th className="px-4 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {items.map((c) => (
                <tr key={c.id}>
                  <td className="px-4 py-3 font-mono text-xs font-semibold">{c.certificateNumber}</td>
                  <td className="px-4 py-3">{c.studentName}</td>
                  <td className="px-4 py-3">{c.courseTitle}</td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-bold ${c.status === 'ISSUED' ? 'bg-teal-50 text-teal-700' : 'bg-rose-50 text-rose-700'}`}>{c.status}</span>
                  </td>
                  <td className="px-4 py-3 text-xs text-slate-500">{c.completionDate}</td>
                  <td className="px-4 py-3">
                    <div className="flex gap-2 text-xs">
                      <Link to={`/verify/${c.verificationCode}`} className="font-semibold text-indigo-600 hover:underline">Verify</Link>
                      <button type="button" onClick={() => void certificateApi.downloadPdf(c.id, `${c.certificateNumber}.pdf`)} className="font-semibold text-slate-700 hover:underline">PDF</button>
                      {c.status === 'ISSUED' && (
                        <button type="button" onClick={() => { setRevoking(c); setReason(''); }} className="font-semibold text-rose-600 hover:underline">Revoke</button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {items.length === 0 && (
                <tr><td colSpan={6} className="px-4 py-8 text-center text-slate-500">No certificates match your filter.</td></tr>
              )}
            </tbody>
          </table>
        </div>

        {revoking && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
            <form onSubmit={handleRevoke} className="w-full max-w-md space-y-4 rounded-2xl bg-white p-6 shadow-xl">
              <h3 className="text-lg font-bold text-slate-900">Revoke {revoking.certificateNumber}?</h3>
              <p className="text-xs text-slate-600">This action marks the certificate as REVOKED on public verification pages.</p>
              <textarea required rows={3} value={reason} onChange={(e) => setReason(e.target.value)}
                placeholder="Enter revocation reason..." className="w-full rounded-lg border border-slate-300 p-2.5 text-sm" />
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setRevoking(null)} className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold">Cancel</button>
                <button type="submit" className="rounded-lg bg-rose-600 px-4 py-1.5 text-xs font-semibold text-white">Confirm Revoke</button>
              </div>
            </form>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
