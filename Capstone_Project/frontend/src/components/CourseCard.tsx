import { Link } from 'react-router-dom';
import { BookOpen, Clock, Star } from 'lucide-react';
import type { Course } from '../types/course';

export function CourseCard({ course }: { course: Course }) {
  const rating = Number(course.averageRating || 0);
  const ratingCount = course.ratingCount || 0;

  return (
    <article className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs transition hover:-translate-y-0.5 hover:border-indigo-200 hover:shadow-md">
      <Link to={`/courses/${course.slug || course.id}`} className="relative block h-40 overflow-hidden bg-slate-100">
        {course.thumbnailUrl ? (
          <img
            src={course.thumbnailUrl}
            alt={course.title}
            loading="lazy"
            className="h-full w-full object-cover transition duration-300 group-hover:scale-[1.03]"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-indigo-50 via-white to-slate-100 text-indigo-600">
            <BookOpen className="h-10 w-10 opacity-70" aria-hidden="true" />
          </div>
        )}
        <span className="absolute top-3 left-3 rounded-full bg-white/95 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700 shadow-xs">
          {course.difficulty}
        </span>
      </Link>

      <div className="flex flex-1 flex-col p-5">
        <div className="flex items-center justify-between gap-2 text-xs text-slate-500">
          <span className="truncate font-medium text-indigo-700">{course.category?.name || 'General'}</span>
          {ratingCount > 0 && (
            <span className="inline-flex shrink-0 items-center gap-1 font-semibold text-slate-800">
              <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" aria-hidden="true" />
              {rating.toFixed(1)}
              <span className="font-normal text-slate-400">({ratingCount})</span>
            </span>
          )}
        </div>

        <h3 className="mt-2 line-clamp-2 text-base font-bold text-slate-900 group-hover:text-indigo-700">
          <Link to={`/courses/${course.slug || course.id}`}>{course.title}</Link>
        </h3>
        <p className="mt-1 text-xs text-slate-500">{course.instructorName}</p>
        <p className="mt-2 line-clamp-2 text-xs leading-relaxed text-slate-600">{course.description}</p>

        <div className="mt-auto flex items-center justify-between gap-2 border-t border-slate-100 pt-4 text-xs text-slate-500">
          <span className="inline-flex items-center gap-1">
            <Clock className="h-3.5 w-3.5" aria-hidden="true" />
            {course.sectionCount} sections · {course.estimatedDurationMinutes > 0 ? `${course.estimatedDurationMinutes} min` : 'Self-paced'}
          </span>
          <Link
            to={`/courses/${course.slug || course.id}`}
            className="font-semibold text-indigo-600 hover:text-indigo-800"
          >
            View Course →
          </Link>
        </div>
      </div>
    </article>
  );
}
