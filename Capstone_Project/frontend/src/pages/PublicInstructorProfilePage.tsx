import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { extractApiError } from '../api/httpClient';
import { userApi } from '../api/userApi';
import type { PublicInstructorProfile } from '../types/user';

export function PublicInstructorProfilePage() {
  const { id } = useParams<{ id: string }>();
  const [instructor, setInstructor] = useState<PublicInstructorProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    let active = true;
    (async () => {
      setLoading(true);
      setError(null);
      try {
        const res = await userApi.getPublicInstructor(id);
        if (active) setInstructor(res);
      } catch (err) {
        if (active) setError(extractApiError(err).message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [id]);

  return (
    <div className="min-h-screen bg-slate-50 px-6 py-12">
      <div className="mx-auto max-w-3xl">
        <Link to="/" className="text-sm font-medium text-indigo-600 hover:text-indigo-500">
          ← Back to LearnSphere
        </Link>

        {loading ? (
          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
            Loading instructor profile...
          </div>
        ) : error || !instructor ? (
          <div className="mt-6 rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
            {error || 'Instructor profile not found.'}
          </div>
        ) : (
          <article className="mt-6 rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
            <div className="flex flex-col items-start gap-6 sm:flex-row sm:items-center">
              <div className="flex h-24 w-24 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-indigo-100 bg-indigo-50 text-3xl font-bold text-indigo-700">
                {instructor.avatarUrl ? (
                  <img
                    src={instructor.avatarUrl}
                    alt={instructor.fullName}
                    className="h-full w-full object-cover"
                  />
                ) : (
                  instructor.fullName.charAt(0).toUpperCase()
                )}
              </div>
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <h1 className="text-2xl font-bold text-slate-900">{instructor.fullName}</h1>
                  {instructor.approvalStatus === 'APPROVED' && (
                    <span className="rounded-full bg-teal-50 px-2.5 py-0.5 text-xs font-semibold text-teal-700">
                      Verified Instructor
                    </span>
                  )}
                </div>
                {instructor.headline && (
                  <p className="mt-1 text-sm text-slate-600">{instructor.headline}</p>
                )}
                <div className="mt-3 flex flex-wrap gap-4 text-xs text-slate-500">
                  {instructor.qualification && <span>Qualification: {instructor.qualification}</span>}
                  {instructor.yearsOfExperience != null && (
                    <span>Experience: {instructor.yearsOfExperience} yrs</span>
                  )}
                </div>
              </div>
            </div>

            {instructor.bio && (
              <section className="mt-6 border-t border-slate-100 pt-6">
                <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">About</h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-6 text-slate-700">{instructor.bio}</p>
              </section>
            )}

            {instructor.expertise && (
              <section className="mt-6 border-t border-slate-100 pt-6">
                <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">Expertise</h2>
                <div className="mt-2 flex flex-wrap gap-2">
                  {instructor.expertise
                    .split(',')
                    .map((item) => item.trim())
                    .filter(Boolean)
                    .map((tag) => (
                      <span
                        key={tag}
                        className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-700"
                      >
                        {tag}
                      </span>
                    ))}
                </div>
              </section>
            )}

            {(instructor.websiteUrl || instructor.linkedinUrl) && (
              <section className="mt-6 flex flex-wrap gap-4 border-t border-slate-100 pt-6 text-sm">
                {instructor.websiteUrl && (
                  <a
                    href={instructor.websiteUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="font-medium text-indigo-600 hover:underline"
                  >
                    Website ↗
                  </a>
                )}
                {instructor.linkedinUrl && (
                  <a
                    href={instructor.linkedinUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="font-medium text-indigo-600 hover:underline"
                  >
                    LinkedIn ↗
                  </a>
                )}
              </section>
            )}
          </article>
        )}
      </div>
    </div>
  );
}
