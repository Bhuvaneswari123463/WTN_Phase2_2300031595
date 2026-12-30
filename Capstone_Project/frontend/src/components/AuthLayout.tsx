import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';

interface AuthLayoutProps {
  title: string;
  subtitle: string;
  children: ReactNode;
  footer?: ReactNode;
}

export function AuthLayout({ title, subtitle, children, footer }: AuthLayoutProps) {
  return (
    <div className="min-h-screen bg-slate-50 lg:grid lg:grid-cols-12">
      <aside className="hidden bg-slate-900 px-10 py-12 text-white lg:col-span-5 lg:flex lg:flex-col lg:justify-between">
        <Link to="/" className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-500 font-bold text-white shadow-sm">
            LS
          </div>
          <span className="text-xl font-bold tracking-tight">LearnSphere</span>
        </Link>

        <div className="space-y-6">
          <h2 className="text-3xl font-semibold leading-tight tracking-tight text-white">
            Structured online learning for students, instructors, and academic teams.
          </h2>
          <p className="text-sm leading-6 text-slate-300">
            Secure role-based access, verified instructor publishing, trackable progress,
            assessments, and shareable course certificates — all through one unified platform.
          </p>
          <div className="grid grid-cols-3 gap-4 border-t border-slate-800 pt-6 text-xs text-slate-300">
            <div>
              <p className="font-semibold text-white">Students</p>
              <p className="mt-1">Learn at your pace and earn verified certificates.</p>
            </div>
            <div>
              <p className="font-semibold text-white">Instructors</p>
              <p className="mt-1">Build curricula, grade assignments, guide learners.</p>
            </div>
            <div>
              <p className="font-semibold text-white">Admins</p>
              <p className="mt-1">Approve instructors and govern platform integrity.</p>
            </div>
          </div>
        </div>

        <p className="text-xs text-slate-400">Protected by JWT, rotating HttpOnly refresh cookies, and CSRF verification.</p>
      </aside>

      <main className="flex min-h-screen items-center justify-center px-6 py-12 lg:col-span-7">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-indigo-600 text-sm font-bold text-white">
              LS
            </div>
            <span className="text-lg font-bold tracking-tight text-slate-900">LearnSphere</span>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">{title}</h1>
            <p className="mt-2 text-sm text-slate-600">{subtitle}</p>
            <div className="mt-6">{children}</div>
          </div>

          {footer && <div className="mt-6 text-center text-sm text-slate-600">{footer}</div>}
        </div>
      </main>
    </div>
  );
}
