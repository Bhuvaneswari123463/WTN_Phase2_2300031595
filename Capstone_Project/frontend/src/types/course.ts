import type { PageResponse } from './auth';

export type CourseDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type CourseStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';

export interface Category {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CourseSection {
  id: string;
  courseId: string;
  title: string;
  description: string | null;
  position: number;
  estimatedDurationMinutes: number;
  createdAt: string;
  updatedAt: string;
}

export interface Course {
  id: string;
  title: string;
  slug: string;
  description: string;
  instructorId: string;
  instructorName: string;
  category: Category;
  difficulty: CourseDifficulty;
  language: string;
  thumbnailUrl: string | null;
  estimatedDurationMinutes: number;
  status: CourseStatus;
  moderationNote: string | null;
  averageRating: number;
  ratingCount: number;
  sectionCount: number;
  learningOutcomes: string[];
  prerequisites: string[];
  sections: CourseSection[];
  publishedAt: string | null;
  archivedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CoursePayload {
  title: string;
  slug?: string;
  description: string;
  categoryId: string;
  difficulty: CourseDifficulty;
  language: string;
  thumbnailUrl?: string;
  estimatedDurationMinutes?: number;
  learningOutcomes?: string[];
  prerequisites?: string[];
}

export interface SectionPayload {
  title: string;
  description?: string;
  estimatedDurationMinutes?: number;
}

export interface CategoryPayload {
  name: string;
  slug?: string;
  description?: string;
  active?: boolean;
}

export interface ReadinessCheckItem {
  code: string;
  label: string;
  passed: boolean;
  detail: string;
}

export interface PublicationReadiness {
  courseId: string;
  ready: boolean;
  contentIntegrationActive: boolean;
  checks: ReadinessCheckItem[];
}

export interface PublicationHistoryItem {
  id: string;
  courseId: string;
  fromStatus: CourseStatus | null;
  toStatus: CourseStatus;
  actorId: string;
  actorRole: string;
  note: string | null;
  createdAt: string;
}

export type CoursePage = PageResponse<Course>;
