import { Link } from 'react-router-dom';
import { GraduationCap } from 'lucide-react';

export function SiteFooter() {
  return (
    <footer className="border-t border-slate-200 bg-white">
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
          <div className="space-y-3">
            <Link to="/" className="flex items-center gap-2">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white">
                <GraduationCap className="h-4 w-4" aria-hidden="true" />
              </div>
              <span className="text-base font-extrabold tracking-tight text-slate-900">
                Learn<span className="text-indigo-600">Sphere</span>
              </span>
            </Link>
            <p className="text-xs leading-relaxed text-slate-500">
              Full-stack microservices learning platform for structured courses, hands-on assignments, timed quizzes, and verified certificates.
            </p>
          </div>

          <div>
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-900">Platform</h3>
            <ul className="mt-3 space-y-2 text-sm text-slate-600">
              <li><Link to="/courses" className="hover:text-indigo-600">Browse Courses</Link></li>
              <li><Link to="/verify" className="hover:text-indigo-600">Verify Certificate</Link></li>
              <li><Link to="/register/student" className="hover:text-indigo-600">Start Learning</Link></li>
            </ul>
          </div>

          <div>
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-900">Teach</h3>
            <ul className="mt-3 space-y-2 text-sm text-slate-600">
              <li><Link to="/register/instructor" className="hover:text-indigo-600">Become an Instructor</Link></li>
              <li><Link to="/login" className="hover:text-indigo-600">Instructor Sign In</Link></li>
            </ul>
          </div>

          <div>
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-900">Account</h3>
            <ul className="mt-3 space-y-2 text-sm text-slate-600">
              <li><Link to="/login" className="hover:text-indigo-600">Sign In</Link></li>
              <li><Link to="/forgot-password" className="hover:text-indigo-600">Reset Password</Link></li>
            </ul>
          </div>
        </div>

        <div className="mt-10 border-t border-slate-100 pt-6 text-center text-xs text-slate-400">
          © {new Date().getFullYear()} LearnSphere LMS. Built with Spring Boot, MySQL, MinIO & React.
        </div>
      </div>
    </footer>
  );
}
