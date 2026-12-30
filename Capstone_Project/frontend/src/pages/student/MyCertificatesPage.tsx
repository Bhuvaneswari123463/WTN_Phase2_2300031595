import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { certificateApi, type CertificateRecord } from '../../api/certificateApi';
import { extractApiError } from '../../api/httpClient';
import { DashboardShell } from '../../components/DashboardShell';

export function MyCertificatesPage() {
  const [certs, setCerts] = useState<CertificateRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewTitle, setPreviewTitle] = useState<string>('');

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const res = await certificateApi.myCertificates(0, 50);
        setCerts(res.content);
      } catch (err) {
        setError(extractApiError(err).message);
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, []);

  useEffect(() => () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
  }, [previewUrl]);

  const handlePreview = async (c: CertificateRecord) => {
    setError(null);
    try {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
      const blob = await certificateApi.downloadPdfBlob(c.id);
      setPreviewUrl(URL.createObjectURL(blob));
      setPreviewTitle(`${c.courseTitle} (${c.certificateNumber})`);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleCopy = async (url: string) => {
    try {
      await navigator.clipboard.writeText(url);
      setNotice('Verification link copied to clipboard.');
    } catch {
      setNotice(url);
    }
  };

  return (
    <DashboardShell title="My Certificates">
      <div className="space-y-6">
        {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}
        {notice && <div className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">{notice}</div>}

        {loading ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
            Loading your certificates...
          </div>
        ) : certs.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center">
            <p className="text-base font-bold text-slate-900">No certificates issued yet</p>
            <p className="mt-1 text-sm text-slate-500">Complete all required lessons, assignments, and quizzes in a course to earn your verified PDF certificate.</p>
            <Link to="/student/my-learning" className="mt-4 inline-flex rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700">
              Go to My Learning
            </Link>
          </div>
        ) : (
          <div className="grid gap-5 md:grid-cols-2">
            {certs.map((c) => (
              <article key={c.id} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Certificate of Completion</p>
                    <h2 className="mt-1 text-lg font-bold text-slate-900">{c.courseTitle}</h2>
                    <p className="mt-0.5 text-xs text-slate-500">Instructor: {c.instructorName}</p>
                  </div>
                  <span className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                    c.status === 'ISSUED' ? 'bg-teal-50 text-teal-700' : 'bg-rose-50 text-rose-700'
                  }`}>
                    {c.status}
                  </span>
                </div>
                <dl className="mt-4 grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-3 text-xs">
                  <div><dt className="text-slate-500">Certificate No.</dt><dd className="font-semibold text-slate-900">{c.certificateNumber}</dd></div>
                  <div><dt className="text-slate-500">Completion Date</dt><dd className="font-semibold text-slate-900">{c.completionDate}</dd></div>
                  <div><dt className="text-slate-500">Verification Code</dt><dd className="font-mono font-semibold text-slate-900">{c.verificationCode}</dd></div>
                  <div><dt className="text-slate-500">PDF Size</dt><dd className="font-semibold text-slate-900">{(c.pdfSizeBytes / 1024).toFixed(1)} KB</dd></div>
                </dl>
                {c.status === 'REVOKED' && c.revokedReason && (
                  <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-xs text-rose-700">Revoked: {c.revokedReason}</p>
                )}
                <div className="mt-4 flex flex-wrap gap-2">
                  <button type="button" onClick={() => void certificateApi.downloadPdf(c.id, `${c.certificateNumber}.pdf`)}
                    className="rounded-lg bg-indigo-600 px-3 py-2 text-xs font-semibold text-white hover:bg-indigo-700">
                    Download PDF
                  </button>
                  <button type="button" onClick={() => void handlePreview(c)}
                    className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50">
                    Preview
                  </button>
                  <Link to={`/verify/${c.verificationCode}`}
                    className="rounded-lg border border-teal-200 bg-teal-50 px-3 py-2 text-xs font-semibold text-teal-800 hover:bg-teal-100">
                    Verify
                  </Link>
                  <button type="button" onClick={() => void handleCopy(c.verificationUrl)}
                    className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50">
                    Copy Link
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}

        {previewUrl && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4">
            <div className="flex h-[85vh] w-full max-w-5xl flex-col overflow-hidden rounded-2xl bg-white shadow-xl">
              <div className="flex items-center justify-between border-b border-slate-200 px-5 py-3">
                <h3 className="text-sm font-bold text-slate-900">{previewTitle}</h3>
                <button type="button" onClick={() => { URL.revokeObjectURL(previewUrl); setPreviewUrl(null); }}
                  className="rounded-lg border border-slate-300 px-3 py-1 text-xs font-semibold text-slate-700">
                  Close
                </button>
              </div>
              <iframe title={previewTitle} src={previewUrl} className="w-full flex-1" />
            </div>
          </div>
        )}
      </div>
    </DashboardShell>
  );
}
