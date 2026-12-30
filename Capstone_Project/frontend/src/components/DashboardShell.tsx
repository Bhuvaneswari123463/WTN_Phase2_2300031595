import { useState, type ReactNode } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  Award,
  BarChart3,
  BookOpen,
  ClipboardCheck,
  Compass,
  FolderKanban,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Menu,
  MessageSquare,
  PlusCircle,
  Shield,
  User,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getDashboardPathForRole } from '../types/auth';

interface NavItem {
  label: string;
  to: string;
  icon: typeof LayoutDashboard;
}

export function DashboardShell({ title, children }: { title: string; children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [loggingOut, setLoggingOut] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);

  if (!user) return null;

  const dashboardPath = getDashboardPathForRole(user.role);
  const navItems: NavItem[] = [
    { label: 'Overview', to: dashboardPath, icon: LayoutDashboard },
    { label: 'Browse Courses', to: '/courses', icon: Compass },
    ...(user.role === 'STUDENT'
      ? [
          { label: 'My Learning', to: '/student/my-learning', icon: BookOpen },
          { label: 'My Analytics', to: '/student/analytics', icon: BarChart3 },
          { label: 'My Certificates', to: '/student/certificates', icon: Award },
          { label: 'Verify Certificate', to: '/verify', icon: Shield },
        ]
      : []),
    ...(user.role === 'INSTRUCTOR'
      ? [
          { label: 'My Courses', to: '/instructor/courses', icon: BookOpen },
          { label: 'Create Course', to: '/instructor/courses/new', icon: PlusCircle },
          { label: 'Students', to: '/instructor/students', icon: Users },
          { label: 'Analytics', to: '/instructor/analytics', icon: BarChart3 },
          { label: 'Reviews', to: '/instructor/feedback', icon: MessageSquare },
        ]
      : []),
    ...(user.role === 'ADMIN'
      ? [
          { label: 'Courses', to: '/admin/courses', icon: FolderKanban },
          { label: 'Enrollments', to: '/admin/enrollments', icon: ClipboardCheck },
          { label: 'Certificates', to: '/admin/certificates', icon: Award },
          { label: 'Platform Analytics', to: '/admin/analytics', icon: BarChart3 },
          { label: 'Users', to: '/admin/users', icon: Users },
        ]
      : []),
  ];

  const accountItems: NavItem[] = [
    { label: 'Profile', to: '/profile', icon: User },
    { label: 'Security', to: '/account/security', icon: Shield },
  ];

  const handleLogout = async () => {
    setLoggingOut(true);
    try {
      await logout();
      navigate('/login', { replace: true });
    } finally {
      setLoggingOut(false);
    }
  };

  const roleBadgeClass =
    user.role === 'ADMIN'
      ? 'bg-rose-50 text-rose-700 border-rose-200'
      : user.role === 'INSTRUCTOR'
        ? 'bg-indigo-50 text-indigo-700 border-indigo-200'
        : 'bg-emerald-50 text-emerald-700 border-emerald-200';

  const renderNavContent = () => (
    <div className="flex h-full flex-col">
      <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-xs">
            <GraduationCap className="h-5 w-5" aria-hidden="true" />
          </div>
          <span className="text-base font-extrabold tracking-tight text-slate-900">
            Learn<span className="text-indigo-600">Sphere</span>
          </span>
        </Link>
        <button
          type="button"
          aria-label="Close sidebar"
          onClick={() => setDrawerOpen(false)}
          className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700 lg:hidden"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <div className="flex-1 overflow-y-auto px-3 py-4">
        <p className="mb-2 px-3 text-[11px] font-bold uppercase tracking-wider text-slate-400">
          Workspace
        </p>
        <nav className="space-y-1" aria-label="Sidebar navigation">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active =
              item.to === dashboardPath
                ? location.pathname === item.to
                : location.pathname === item.to || location.pathname.startsWith(`${item.to}/`);
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setDrawerOpen(false)}
                className={`flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                  active
                    ? 'bg-indigo-50 text-indigo-700'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`}
              >
                <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-indigo-600' : 'text-slate-400'}`} aria-hidden="true" />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <p className="mt-6 mb-2 px-3 text-[11px] font-bold uppercase tracking-wider text-slate-400">
          Account
        </p>
        <nav className="space-y-1" aria-label="Account navigation">
          {accountItems.map((item) => {
            const Icon = item.icon;
            const active = location.pathname === item.to;
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setDrawerOpen(false)}
                className={`flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                  active
                    ? 'bg-indigo-50 text-indigo-700'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`}
              >
                <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-indigo-600' : 'text-slate-400'}`} aria-hidden="true" />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      <div className="border-t border-slate-100 p-4">
        <div className="mb-3 flex items-center gap-3">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-xs font-bold text-indigo-700">
            {(user.fullName || 'U').slice(0, 2).toUpperCase()}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-slate-900">{user.fullName}</p>
            <p className="truncate text-xs text-slate-500">{user.email}</p>
          </div>
        </div>
        <button
          type="button"
          onClick={handleLogout}
          disabled={loggingOut}
          className="flex w-full items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50 disabled:opacity-60"
        >
          <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
          {loggingOut ? 'Signing out...' : 'Sign out'}
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50">
      {/* Desktop sidebar */}
      <aside className="sticky top-0 hidden h-screen w-64 shrink-0 border-r border-slate-200 bg-white lg:block">
        {renderNavContent()}
      </aside>

      {/* Mobile slide-out sidebar */}
      {drawerOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-900/40 backdrop-blur-[1px]"
            onClick={() => setDrawerOpen(false)}
          />
          <aside className="relative z-10 h-full w-72 max-w-[85vw] bg-white shadow-xl">
            {renderNavContent()}
          </aside>
        </div>
      )}

      {/* Main area */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex items-center justify-between gap-4 border-b border-slate-200 bg-white/95 px-4 py-3.5 backdrop-blur sm:px-6 lg:px-8">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              aria-label="Open navigation menu"
              onClick={() => setDrawerOpen(true)}
              className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-slate-200 text-slate-700 lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>
            <h1 className="truncate text-lg font-bold tracking-tight text-slate-900 sm:text-xl">
              {title}
            </h1>
          </div>
          <span className={`shrink-0 rounded-full border px-2.5 py-0.5 text-xs font-semibold ${roleBadgeClass}`}>
            {user.role}
          </span>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          {children}
        </main>
      </div>
    </div>
  );
}
