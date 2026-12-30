import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { extractApiError } from '../api/httpClient';
import { userApi } from '../api/userApi';
import { DashboardShell } from '../components/DashboardShell';
import { useAuth } from '../context/AuthContext';
import type { UserProfile } from '../types/user';

export function ProfilePage() {
  const { refreshUser } = useAuth();
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [uploadingAvatar, setUploadingAvatar] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  // Editable form fields
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [headline, setHeadline] = useState('');
  const [bio, setBio] = useState('');
  const [avatarUrl, setAvatarUrl] = useState('');
  const [websiteUrl, setWebsiteUrl] = useState('');
  const [linkedinUrl, setLinkedinUrl] = useState('');
  const [timezone, setTimezone] = useState('UTC');
  const [emailNotifications, setEmailNotifications] = useState(true);
  // Student
  const [education, setEducation] = useState('');
  const [interests, setInterests] = useState('');
  // Instructor
  const [expertise, setExpertise] = useState('');
  const [qualification, setQualification] = useState('');
  const [yearsOfExperience, setYearsOfExperience] = useState<string>('');

  const applyProfile = (p: UserProfile) => {
    setProfile(p);
    setFullName(p.fullName || '');
    setPhoneNumber(p.phoneNumber || '');
    setHeadline(p.headline || '');
    setBio(p.bio || '');
    setAvatarUrl(p.avatarUrl || '');
    setWebsiteUrl(p.websiteUrl || '');
    setLinkedinUrl(p.linkedinUrl || '');
    setTimezone(p.timezone || 'UTC');
    setEmailNotifications(p.emailNotifications);
    setEducation(p.studentProfile?.education || '');
    setInterests(p.studentProfile?.interests || '');
    setExpertise(p.instructorProfile?.expertise || '');
    setQualification(p.instructorProfile?.qualification || '');
    setYearsOfExperience(
      p.instructorProfile?.yearsOfExperience != null
        ? String(p.instructorProfile.yearsOfExperience)
        : '',
    );
  };

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      setError(null);
      try {
        const data = await userApi.getMyProfile();
        if (active) applyProfile(data);
      } catch (err) {
        if (active) setError(extractApiError(err).message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  const handleAvatarChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !profile) return;
    setError(null);
    setSuccess(null);
    setUploadingAvatar(true);
    try {
      const uploaded = await userApi.uploadAvatar(file);
      const updated = await userApi.updateMyProfile({
        fullName: fullName.trim() || profile.fullName,
        phoneNumber: phoneNumber || undefined,
        headline: headline || undefined,
        bio: bio || undefined,
        avatarUrl: uploaded.avatarUrl,
        websiteUrl: websiteUrl || undefined,
        linkedinUrl: linkedinUrl || undefined,
        timezone,
        emailNotifications,
        education: profile.role === 'STUDENT' ? education || undefined : undefined,
        interests: profile.role === 'STUDENT' ? interests || undefined : undefined,
        expertise: profile.role === 'INSTRUCTOR' ? expertise || undefined : undefined,
        qualification: profile.role === 'INSTRUCTOR' ? qualification || undefined : undefined,
        yearsOfExperience:
          profile.role === 'INSTRUCTOR' && yearsOfExperience !== ''
            ? Number(yearsOfExperience)
            : null,
      });
      applyProfile(updated);
      setSuccess('Profile picture uploaded and saved.');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setUploadingAvatar(false);
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!profile) return;
    setError(null);
    setSuccess(null);
    setFieldErrors({});
    setSaving(true);
    try {
      const updated = await userApi.updateMyProfile({
        fullName,
        phoneNumber,
        headline,
        bio,
        avatarUrl,
        websiteUrl,
        linkedinUrl,
        timezone,
        emailNotifications,
        education: profile.role === 'STUDENT' ? education : undefined,
        interests: profile.role === 'STUDENT' ? interests : undefined,
        expertise: profile.role === 'INSTRUCTOR' ? expertise : undefined,
        qualification: profile.role === 'INSTRUCTOR' ? qualification : undefined,
        yearsOfExperience:
          profile.role === 'INSTRUCTOR' && yearsOfExperience !== ''
            ? Number(yearsOfExperience)
            : null,
      });
      applyProfile(updated);
      await refreshUser();
      setSuccess('Your profile has been updated.');
    } catch (err) {
      const parsed = extractApiError(err);
      setError(parsed.message);
      setFieldErrors(parsed.fieldErrors);
    } finally {
      setSaving(false);
    }
  };

  const title =
    profile?.role === 'INSTRUCTOR'
      ? 'Instructor Profile'
      : profile?.role === 'STUDENT'
        ? 'Student Profile'
        : 'Profile';

  return (
    <DashboardShell title={title}>
      {loading ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
          Loading your profile...
        </div>
      ) : !profile ? (
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-700">
          {error || 'Unable to load profile.'}
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          <aside className="space-y-4 lg:col-span-4">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-xs">
              <div className="mx-auto flex h-24 w-24 items-center justify-center overflow-hidden rounded-full border-2 border-indigo-100 bg-indigo-50 text-2xl font-bold text-indigo-700">
                {avatarUrl ? (
                  <img src={avatarUrl} alt={profile.fullName} className="h-full w-full object-cover" />
                ) : (
                  profile.fullName.charAt(0).toUpperCase()
                )}
              </div>
              <h2 className="mt-4 text-lg font-semibold text-slate-900">{profile.fullName}</h2>
              <p className="text-sm text-slate-500">{profile.email}</p>

              <div className="mt-4">
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  onChange={(e) => void handleAvatarChange(e)}
                  className="hidden"
                />
                <button
                  type="button"
                  disabled={uploadingAvatar}
                  onClick={() => fileInputRef.current?.click()}
                  className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50 disabled:opacity-60"
                >
                  {uploadingAvatar ? 'Uploading...' : 'Upload profile picture'}
                </button>
                <p className="mt-1.5 text-[11px] text-slate-400">PNG, JPEG, or WEBP (max 2 MB)</p>
              </div>

              {profile.role === 'INSTRUCTOR' && (
                <div className="mt-5 space-y-2 border-t border-slate-100 pt-4 text-left text-xs">
                  <div className="flex items-center justify-between">
                    <span className="text-slate-500">Approval status</span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 font-semibold ${
                        profile.instructorProfile?.approvalStatus === 'APPROVED'
                          ? 'bg-teal-50 text-teal-700'
                          : profile.instructorProfile?.approvalStatus === 'REJECTED'
                            ? 'bg-rose-50 text-rose-700'
                            : 'bg-amber-50 text-amber-800'
                      }`}
                    >
                      {profile.instructorProfile?.approvalStatus ?? 'PENDING'}
                    </span>
                  </div>
                  {profile.instructorProfile?.reviewNote && (
                    <p className="rounded-md bg-slate-50 p-2 text-slate-600">
                      Note: {profile.instructorProfile.reviewNote}
                    </p>
                  )}
                  <Link
                    to={`/instructors/${profile.userId}`}
                    className="block pt-2 text-center font-semibold text-indigo-600 hover:text-indigo-500"
                  >
                    View public instructor profile →
                  </Link>
                </div>
              )}

              <div className="mt-4 border-t border-slate-100 pt-3 text-xs text-slate-500">
                Member since {new Date(profile.createdAt).toLocaleDateString()}
              </div>
            </div>
          </aside>

          <section className="lg:col-span-8">
            <form
              onSubmit={(e) => void handleSubmit(e)}
              className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs"
              noValidate
            >
              {error && (
                <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
                  {error}
                </div>
              )}
              {success && (
                <div role="status" className="rounded-lg border border-teal-200 bg-teal-50 px-4 py-3 text-sm text-teal-800">
                  {success}
                </div>
              )}

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="fullName" className="block text-sm font-medium text-slate-700">
                    Full name
                  </label>
                  <input
                    id="fullName"
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                  {fieldErrors.fullName && <p className="mt-1 text-xs text-rose-600">{fieldErrors.fullName}</p>}
                </div>
                <div>
                  <label htmlFor="phoneNumber" className="block text-sm font-medium text-slate-700">
                    Phone number
                  </label>
                  <input
                    id="phoneNumber"
                    type="tel"
                    value={phoneNumber}
                    onChange={(e) => setPhoneNumber(e.target.value)}
                    placeholder="+1 555 010 9999"
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                  {fieldErrors.phoneNumber && (
                    <p className="mt-1 text-xs text-rose-600">{fieldErrors.phoneNumber}</p>
                  )}
                </div>
              </div>

              <div>
                <label htmlFor="headline" className="block text-sm font-medium text-slate-700">
                  Headline
                </label>
                <input
                  id="headline"
                  type="text"
                  value={headline}
                  onChange={(e) => setHeadline(e.target.value)}
                  placeholder="Short professional or academic tagline"
                  className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                />
              </div>

              <div>
                <label htmlFor="bio" className="block text-sm font-medium text-slate-700">
                  Biography
                </label>
                <textarea
                  id="bio"
                  rows={4}
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                  placeholder="Share your background, goals, or teaching philosophy..."
                  className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                />
              </div>

              {profile.role === 'STUDENT' && (
                <div className="grid gap-4 border-t border-slate-100 pt-4 sm:grid-cols-2">
                  <div>
                    <label htmlFor="education" className="block text-sm font-medium text-slate-700">
                      Education
                    </label>
                    <input
                      id="education"
                      type="text"
                      value={education}
                      onChange={(e) => setEducation(e.target.value)}
                      placeholder="B.S. Computer Science"
                      className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                    />
                  </div>
                  <div>
                    <label htmlFor="interests" className="block text-sm font-medium text-slate-700">
                      Learning interests
                    </label>
                    <input
                      id="interests"
                      type="text"
                      value={interests}
                      onChange={(e) => setInterests(e.target.value)}
                      placeholder="Java, Cloud, AI, System Design"
                      className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                    />
                  </div>
                </div>
              )}

              {profile.role === 'INSTRUCTOR' && (
                <div className="grid gap-4 border-t border-slate-100 pt-4 sm:grid-cols-3">
                  <div>
                    <label htmlFor="expertise" className="block text-sm font-medium text-slate-700">
                      Expertise
                    </label>
                    <input
                      id="expertise"
                      type="text"
                      value={expertise}
                      onChange={(e) => setExpertise(e.target.value)}
                      placeholder="Spring Boot, Microservices"
                      className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                    />
                  </div>
                  <div>
                    <label htmlFor="qualification" className="block text-sm font-medium text-slate-700">
                      Qualification
                    </label>
                    <input
                      id="qualification"
                      type="text"
                      value={qualification}
                      onChange={(e) => setQualification(e.target.value)}
                      placeholder="M.S. Software Engineering"
                      className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                    />
                  </div>
                  <div>
                    <label htmlFor="yearsOfExperience" className="block text-sm font-medium text-slate-700">
                      Years of experience
                    </label>
                    <input
                      id="yearsOfExperience"
                      type="number"
                      min={0}
                      max={70}
                      value={yearsOfExperience}
                      onChange={(e) => setYearsOfExperience(e.target.value)}
                      className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                    />
                    {fieldErrors.yearsOfExperience && (
                      <p className="mt-1 text-xs text-rose-600">{fieldErrors.yearsOfExperience}</p>
                    )}
                  </div>
                </div>
              )}

              <div className="grid gap-4 border-t border-slate-100 pt-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="websiteUrl" className="block text-sm font-medium text-slate-700">
                    Website URL
                  </label>
                  <input
                    id="websiteUrl"
                    type="url"
                    value={websiteUrl}
                    onChange={(e) => setWebsiteUrl(e.target.value)}
                    placeholder="https://example.com"
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                </div>
                <div>
                  <label htmlFor="linkedinUrl" className="block text-sm font-medium text-slate-700">
                    LinkedIn URL
                  </label>
                  <input
                    id="linkedinUrl"
                    type="url"
                    value={linkedinUrl}
                    onChange={(e) => setLinkedinUrl(e.target.value)}
                    placeholder="https://linkedin.com/in/username"
                    className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 pt-4">
                <label className="flex items-center gap-2 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={emailNotifications}
                    onChange={(e) => setEmailNotifications(e.target.checked)}
                    className="h-4 w-4 rounded border-slate-300 text-indigo-600"
                  />
                  Receive email notifications
                </label>

                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-60"
                >
                  {saving ? 'Saving changes...' : 'Save profile'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
    </DashboardShell>
  );
}
