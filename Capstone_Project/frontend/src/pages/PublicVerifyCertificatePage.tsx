import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { certificateApi, type PublicVerificationResult } from '../api/certificateApi';
import { extractApiError } from '../api/httpClient';
import { PublicNavbar } from '../components/PublicNavbar';
import { SiteFooter } from '../components/SiteFooter';

export function PublicVerifyCertificatePage() {
  const { identifier: paramId = '' } = useParams();
  const navigate = useNavigate();
  const [input, setInput] = useState(paramId);
  const [result, setResult] = useState<PublicVerificationResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const runVerify = async (code: string) => {
    const trimmed = code.trim();
    if (!trimmed) return;
    setLoading(true);
    setError(null);
    try {
      setResult(await certificateApi.verifyPublic(trimmed));
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setInput(paramId);
    if (paramId) void runVerify(paramId);
  }, [paramId]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim()) return;
    navigate(`/verify/${encodeURIComponent(input.trim())}`);
  };

  return (
    <div className="flex min-h-screen flex-col bg-slate-50">
      <PublicNavbar />
      <main className="mx-auto w-full max-w-2xl flex-1 px-4 py-12">
        <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
          <h1 className="text-2xl font-extrabold text-slate-900">Certificate Verification</h1>
          <p className="mt-1 text-sm text-slate-600">
            Enter a LearnSphere certificate number (e.g., <span className="font-mono">LS-2026-XXXXXXXX</span>) or verification code to confirm authenticity.
          </p>

          <form onSubmit={handleSubmit} className="mt-5 flex gap-3">
            <input
              type="text"
              required
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Enter verification code or certificate number..."
              className="flex-1 rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            />
            <button
              type="submit"
              disabled={loading}
              className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              {loading ? 'Checking...' : 'Verify'}
            </button>
          </form>

          {error && <div role="alert" className="mt-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

          {result && (
            <div className={`mt-6 rounded-2xl border p-6 ${
              result.valid
                ? 'border-teal-200 bg-teal-50'
                : result.status === 'REVOKED'
                  ? 'border-amber-300 bg-amber-50'
                  : 'border-rose-200 bg-rose-50'
            }`}>
              <p className="text-xs font-extrabold uppercase tracking-wider text-slate-700">
                Verification Status: {result.status}
              </p>
              <h2 className="mt-1 text-xl font-bold text-slate-900">{result.message}</h2>

              {result.certificateNumber && (
                <dl className="mt-4 grid gap-3 text-sm sm:grid-cols-2">
                  <div><dt className="text-xs text-slate-500">Student Name</dt><dd className="font-bold text-slate-900">{result.studentName}</dd></div>
                  <div><dt className="text-xs text-slate-500">Course Title</dt><dd className="font-bold text-slate-900">{result.courseTitle}</dd></div>
                  <div><dt className="text-xs text-slate-500">Instructor</dt><dd className="font-semibold text-slate-800">{result.instructorName}</dd></div>
                  <div><dt className="text-xs text-slate-500">Completion Date</dt><dd className="font-semibold text-slate-800">{result.completionDate}</dd></div>
                  <div><dt className="text-xs text-slate-500">Certificate Number</dt><dd className="font-mono font-semibold text-slate-800">{result.certificateNumber}</dd></div>
                  <div><dt className="text-xs text-slate-500">Issued On</dt><dd className="font-semibold text-slate-800">{result.issuedAt ? new Date(result.issuedAt).toLocaleDateString() : '-'}</dd></div>
                </dl>
              )}

              {result.status === 'REVOKED' && result.revokedReason && (
                <p className="mt-4 rounded-lg bg-white/80 px-3 py-2 text-xs font-medium text-amber-900">
                  Revocation Reason: {result.revokedReason}
                </p>
              )}
            </div>
          )}
        </div>
      </main>
      <SiteFooter />
    </div>
  );
}
