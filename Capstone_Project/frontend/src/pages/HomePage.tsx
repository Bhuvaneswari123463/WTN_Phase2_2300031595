import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Award,
  BookOpen,
  CheckCircle2,
  ClipboardCheck,
  Search,
  ShieldCheck,
  Sparkles,
  Users,
} from 'lucide-react';
import { courseApi } from '../api/courseApi';
import { CourseCard } from '../components/CourseCard';
import { PublicNavbar } from '../components/PublicNavbar';
import { SiteFooter } from '../components/SiteFooter';
import { SkeletonCard } from '../components/ui/Primitives';
import type { Category, Course } from '../types/course';

export function HomePage() {
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const [courses, setCourses] = useState<Course[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      try {
        const [catRes, cRes] = await Promise.all([
          courseApi.listCategories(),
          courseApi.searchCatalog({ page: 0, size: 6, sort: 'publishedAt,desc' }),
        ]);
        setCategories(catRes);
        setCourses(cRes.content);
      } catch {
        setCourses([]);
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const q = search.trim();
    navigate(q ? `/courses?q=${encodeURIComponent(q)}` : '/courses');
  };

  return (
    <div className="flex min-h-screen flex-col bg-slate-50">
      <PublicNavbar />

      <main className="flex-1">
        {/* Hero */}
        <section className="border-b border-slate-200 bg-white">
          <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 sm:py-24 lg:px-8">
            <div className="mx-auto max-w-3xl text-center">
              <span className="inline-flex items-center gap-1.5 rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
                <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
                Structured learning, verified credentials
              </span>
              <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl">
                Build real skills with <span className="text-indigo-600">LearnSphere</span>
              </h1>
              <p className="mt-4 text-base leading-relaxed text-slate-600 sm:text-lg">
                Master practical subjects through structured lessons, hands-on assignments, timed quizzes, and QR-verified certificates of completion.
              </p>

              <form onSubmit={handleSearch} className="mx-auto mt-8 flex max-w-xl flex-col gap-2 sm:flex-row">
                <div className="relative flex-1">
                  <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" aria-hidden="true" />
                  <input
                    type="search"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Search courses (e.g., Java, Programming)..."
                    aria-label="Search courses"
                    className="w-full rounded-xl border border-slate-300 bg-white py-3 pr-4 pl-10 text-sm outline-none focus:border-indigo-600 focus:ring-2 focus:ring-indigo-100"
                  />
                </div>
                <button
                  type="submit"
                  className="rounded-xl bg-indigo-600 px-6 py-3 text-sm font-semibold text-white transition hover:bg-indigo-700"
                >
                  Explore Courses
                </button>
              </form>

              <div className="mt-6 flex flex-wrap items-center justify-center gap-3 text-sm">
                <Link to="/register/student" className="font-semibold text-indigo-600 hover:underline">
                  Join as a Student →
                </Link>
                <span className="text-slate-300">|</span>
                <Link to="/register/instructor" className="font-semibold text-slate-600 hover:text-indigo-600">
                  Teach on LearnSphere
                </Link>
              </div>
            </div>
          </div>
        </section>

        {/* Categories */}
        {categories.length > 0 && (
          <section className="mx-auto max-w-7xl px-4 pt-12 sm:px-6 lg:px-8">
            <h2 className="text-sm font-bold uppercase tracking-wider text-slate-500">
              Explore Categories
            </h2>
            <div className="mt-4 flex flex-wrap gap-2.5">
              {categories.map((cat) => (
                <Link
                  key={cat.id}
                  to={`/courses?categoryId=${encodeURIComponent(cat.id)}`}
                  className="rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 shadow-xs transition hover:border-indigo-300 hover:bg-indigo-50 hover:text-indigo-700"
                >
                  {cat.name}
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* Featured Published Courses (REAL data only!) */}
        <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <h2 className="text-2xl font-extrabold tracking-tight text-slate-900">
                Featured Published Courses
              </h2>
              <p className="mt-1 text-sm text-slate-600">
                Live courses curated and published by approved instructors.
              </p>
            </div>
            <Link to="/courses" className="text-sm font-semibold text-indigo-600 hover:text-indigo-800">
              View all courses →
            </Link>
          </div>

          <div className="mt-7 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {loading
              ? [1, 2, 3].map((i) => <SkeletonCard key={i} />)
              : courses.map((c) => <CourseCard key={c.id} course={c} />)}
          </div>
          {!loading && courses.length === 0 && (
            <p className="mt-6 rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
              No published courses are available yet. Check back soon!
            </p>
          )}
        </section>

        {/* How It Works */}
        <section className="border-y border-slate-200 bg-white">
          <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
            <h2 className="text-center text-2xl font-extrabold tracking-tight text-slate-900">
              How LearnSphere Works
            </h2>
            <div className="mt-10 grid gap-6 md:grid-cols-3">
              {[
                {
                  icon: BookOpen,
                  title: '1. Learn with Structure',
                  text: 'Enroll for free in published courses with organized video, text, and downloadable PDF lessons.',
                },
                {
                  icon: ClipboardCheck,
                  title: '2. Prove Your Skills',
                  text: 'Submit real assignments for instructor feedback and take timed, auto-graded quizzes.',
                },
                {
                  icon: Award,
                  title: '3. Earn Verified Certificates',
                  text: 'Complete every required activity to unlock a downloadable PDF certificate with a scannable QR code.',
                },
              ].map((step) => {
                const Icon = step.icon;
                return (
                  <div key={step.title} className="rounded-2xl border border-slate-200 bg-slate-50/70 p-6">
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-indigo-100 text-indigo-700">
                      <Icon className="h-5 w-5" aria-hidden="true" />
                    </div>
                    <h3 className="mt-4 text-base font-bold text-slate-900">{step.title}</h3>
                    <p className="mt-2 text-sm leading-relaxed text-slate-600">{step.text}</p>
                  </div>
                );
              })}
            </div>
          </div>
        </section>

        {/* Role Benefits */}
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <div className="grid gap-6 lg:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <div className="flex items-center gap-2 text-emerald-700">
                <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
                <span className="text-xs font-bold uppercase tracking-wider">For Students</span>
              </div>
              <h3 className="mt-3 text-lg font-bold text-slate-900">Guided progress tracking</h3>
              <p className="mt-2 text-sm text-slate-600">
                Resume lessons where you left off, track required activities separately from optional bonuses, and download earned certificates anytime.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <div className="flex items-center gap-2 text-indigo-700">
                <Users className="h-5 w-5" aria-hidden="true" />
                <span className="text-xs font-bold uppercase tracking-wider">For Instructors</span>
              </div>
              <h3 className="mt-3 text-lg font-bold text-slate-900">Complete authoring studio</h3>
              <p className="mt-2 text-sm text-slate-600">
                Build sections, upload videos and PDFs, configure assignments, author versioned quizzes, grade submissions, and respond to student reviews.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
              <div className="flex items-center gap-2 text-slate-800">
                <ShieldCheck className="h-5 w-5" aria-hidden="true" />
                <span className="text-xs font-bold uppercase tracking-wider">Public Verification</span>
              </div>
              <h3 className="mt-3 text-lg font-bold text-slate-900">Instant credential checks</h3>
              <p className="mt-2 text-sm text-slate-600">
                Anyone can confirm a certificate’s authenticity via its unique code or QR link with zero private student data exposed.
              </p>
              <Link to="/verify" className="mt-3 inline-flex text-xs font-semibold text-indigo-600 hover:underline">
                Verify a certificate →
              </Link>
            </div>
          </div>
        </section>
      </main>

      <SiteFooter />
    </div>
  );
}
