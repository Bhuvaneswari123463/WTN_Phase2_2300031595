import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { extractApiError, type ParsedApiError } from '../api/httpClient';
import { AuthLayout } from '../components/AuthLayout';
import { PasswordChecklist } from '../components/PasswordChecklist';
import { useAuth } from '../context/AuthContext';
import { getDashboardPathForRole } from '../types/auth';

interface RegisterPageProps {
  defaultRole?: 'STUDENT' | 'INSTRUCTOR';
}

export function RegisterPage({ defaultRole = 'STUDENT' }: RegisterPageProps) {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [role, setRole] = useState<'STUDENT' | 'INSTRUCTOR'>(defaultRole);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState<ParsedApiError | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setFieldErrors({});
    if (password !== confirmPassword) {
      setFieldErrors({ confirmPassword: 'Passwords do not match' });
      return;
    }

    setSubmitting(true);
    try {
      const user = await register({ fullName, email, password, role });
      navigate(getDashboardPathForRole(user.role), { replace: true });
    } catch (err) {
      const parsed = extractApiError(err);
      setError(parsed);
      setFieldErrors(parsed.fieldErrors);
    } finally {
      setSubmitting(false);
    }
  };

  const isInstructor = role === 'INSTRUCTOR';

  return (
    <AuthLayout
      title={isInstructor ? 'Create instructor account' : 'Create student account'}
      subtitle={
        isInstructor
          ? 'Join LearnSphere to build courses. An administrator must approve your account before publishing.'
          : 'Start learning with structured courses, assessments, and verified certificates.'
      }
      footer={
        <p>
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-indigo-600 hover:text-indigo-500">
            Sign in
          </Link>
        </p>
      }
    >
      <div className="mb-5 grid grid-cols-2 gap-1 rounded-lg bg-slate-100 p-1">
        <button
          type="button"
          onClick={() => setRole('STUDENT')}
          className={`rounded-md py-2 text-sm font-medium transition ${
            !isInstructor ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Student
        </button>
        <button
          type="button"
          onClick={() => setRole('INSTRUCTOR')}
          className={`rounded-md py-2 text-sm font-medium transition ${
            isInstructor ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Instructor
        </button>
      </div>

      {isInstructor && (
        <div className="mb-4 rounded-lg border border-amber-200 bg-amber-50 px-3.5 py-2.5 text-xs text-amber-800">
          Instructor accounts require administrator approval before publishing courses to the catalog.
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {error && (
          <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            <p className="font-medium">{error.message}</p>
            {error.hint && <p className="mt-1.5 text-xs text-rose-800">{error.hint}</p>}
            {(error.status || error.correlationId) && (
              <p className="mt-1.5 font-mono text-[11px] text-rose-600">
                {error.status ? `HTTP ${error.status}` : ''}
                {error.code ? ` (${error.code})` : ''}
                {error.correlationId ? ` · Ref: ${error.correlationId}` : ''}
              </p>
            )}
          </div>
        )}

        <div>
          <label htmlFor="fullName" className="block text-sm font-medium text-slate-700">
            Full name
          </label>
          <input
            id="fullName"
            type="text"
            autoComplete="name"
            required
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs outline-none transition focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            placeholder="Alex Rivera"
          />
          {fieldErrors.fullName && <p className="mt-1 text-xs text-rose-600">{fieldErrors.fullName}</p>}
        </div>

        <div>
          <label htmlFor="email" className="block text-sm font-medium text-slate-700">
            Email address
          </label>
          <input
            id="email"
            type="email"
            autoComplete="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs outline-none transition focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            placeholder="you@example.com"
          />
          {fieldErrors.email && <p className="mt-1 text-xs text-rose-600">{fieldErrors.email}</p>}
        </div>

        <div>
          <label htmlFor="password" className="block text-sm font-medium text-slate-700">
            Password
          </label>
          <input
            id="password"
            type="password"
            autoComplete="new-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs outline-none transition focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            placeholder="Create a strong password"
          />
          <PasswordChecklist password={password} />
          {fieldErrors.password && <p className="mt-1 text-xs text-rose-600">{fieldErrors.password}</p>}
        </div>

        <div>
          <label htmlFor="confirmPassword" className="block text-sm font-medium text-slate-700">
            Confirm password
          </label>
          <input
            id="confirmPassword"
            type="password"
            autoComplete="new-password"
            required
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs outline-none transition focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
            placeholder="Re-enter your password"
          />
          {fieldErrors.confirmPassword && (
            <p className="mt-1 text-xs text-rose-600">{fieldErrors.confirmPassword}</p>
          )}
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 disabled:opacity-60"
        >
          {submitting
            ? 'Creating account...'
            : isInstructor
              ? 'Register as instructor'
              : 'Register as student'}
        </button>
      </form>
    </AuthLayout>
  );
}
