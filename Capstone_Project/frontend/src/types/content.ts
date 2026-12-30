export type LessonType = 'TEXT' | 'VIDEO' | 'DOCUMENT';

export interface LessonMaterial {
  id: string;
  assetId: string;
  title: string;
  description: string | null;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  downloadable: boolean;
  displayOrder: number;
  isVideo: boolean;
  isPdf: boolean;
  isImage: boolean;
  streamUrl: string | null;
  downloadUrl: string | null;
  createdAt: string;
}

export interface Lesson {
  id: string;
  courseId: string;
  sectionId: string;
  title: string;
  description: string | null;
  lessonType: LessonType;
  textContent: string | null;
  videoDurationSeconds: number;
  position: number;
  requiredForCompletion: boolean;
  previewEnabled: boolean;
  published: boolean;
  publishedAt: string | null;
  materials: LessonMaterial[];
  createdAt: string;
  updatedAt: string;
}

export interface LessonPayload {
  courseId: string;
  sectionId: string;
  title: string;
  description?: string;
  lessonType: LessonType;
  textContent?: string;
  videoDurationSeconds?: number;
  requiredForCompletion?: boolean;
  previewEnabled?: boolean;
}

export interface StreamTicket {
  fileId: string;
  ticket: string;
  streamUrl: string;
  expiresInSeconds: number;
}

export interface ThumbnailUploadResult {
  assetId: string;
  thumbnailUrl: string;
  contentType: string;
  fileSizeBytes: number;
}

export interface ProgressSummary {
  enrollmentId: string;
  courseId: string;
  status: string;
  completedLessonsCount: number;
  totalLessonsSnapshot: number;
  progressPercentage: number;
  lastAccessedLessonId: string | null;
  lastAccessedAt: string | null;
  contentLessonsAvailable: boolean;
  pendingIntegrationNote: string | null;
  lessons: {
    lessonId: string;
    completed: boolean;
    completedAt: string | null;
    lastAccessedAt: string;
  }[];
}
