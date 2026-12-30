import { httpClient } from './httpClient';
import type {
  Lesson,
  LessonMaterial,
  LessonPayload,
  ProgressSummary,
  StreamTicket,
  ThumbnailUploadResult,
} from '../types/content';

export const contentApi = {
  async listPublicOutline(courseId: string): Promise<Lesson[]> {
    const { data } = await httpClient.get<Lesson[]>(`/content/public/courses/${courseId}/outline`);
    return data;
  },

  async getPublicPreviewLesson(lessonId: string): Promise<Lesson> {
    const { data } = await httpClient.get<Lesson>(`/content/public/lessons/${lessonId}`);
    return data;
  },

  async listCourseLessons(courseId: string): Promise<Lesson[]> {
    const { data } = await httpClient.get<Lesson[]>(`/content/courses/${courseId}/lessons`);
    return data;
  },

  async createLesson(payload: LessonPayload): Promise<Lesson> {
    const { data } = await httpClient.post<Lesson>('/content/lessons', payload);
    return data;
  },

  async updateLesson(lessonId: string, payload: LessonPayload): Promise<Lesson> {
    const { data } = await httpClient.put<Lesson>(`/content/lessons/${lessonId}`, payload);
    return data;
  },

  async deleteLesson(lessonId: string): Promise<void> {
    await httpClient.delete(`/content/lessons/${lessonId}`);
  },

  async setLessonPublished(lessonId: string, published: boolean): Promise<Lesson> {
    const { data } = await httpClient.patch<Lesson>(`/content/lessons/${lessonId}/publish`, { published });
    return data;
  },

  async reorderSectionLessons(sectionId: string, lessonIds: string[]): Promise<Lesson[]> {
    const { data } = await httpClient.patch<Lesson[]>(`/content/sections/${sectionId}/reorder`, { lessonIds });
    return data;
  },

  async uploadMaterial(
    lessonId: string,
    file: File,
    title: string,
    downloadable: boolean,
    onProgress?: (pct: number) => void,
  ): Promise<LessonMaterial> {
    const form = new FormData();
    form.append('file', file);
    if (title.trim()) form.append('title', title.trim());
    form.append('downloadable', String(downloadable));
    const { data } = await httpClient.post<LessonMaterial>(`/content/lessons/${lessonId}/materials`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 300000,
      onUploadProgress: (evt) => {
        if (onProgress && evt.total) {
          onProgress(Math.round((evt.loaded * 100) / evt.total));
        }
      },
    });
    return data;
  },

  async uploadThumbnail(courseId: string, file: File): Promise<ThumbnailUploadResult> {
    const form = new FormData();
    form.append('file', file);
    const { data } = await httpClient.post<ThumbnailUploadResult>(`/content/courses/${courseId}/thumbnail`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  async deleteFile(fileId: string): Promise<void> {
    await httpClient.delete(`/content/files/${fileId}`);
  },

  async issueStreamTicket(fileId: string): Promise<StreamTicket> {
    const { data } = await httpClient.post<StreamTicket>(`/content/files/${fileId}/stream-ticket`);
    return data;
  },

  async downloadFile(fileId: string, filename: string): Promise<void> {
    const { data } = await httpClient.get(`/content/files/${fileId}/download`, {
      responseType: 'blob',
    });
    const url = URL.createObjectURL(data as Blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  },

  async getProgress(courseId: string): Promise<ProgressSummary> {
    const { data } = await httpClient.get<ProgressSummary>(`/enrollments/course/${courseId}/progress`);
    return data;
  },

  async setLessonComplete(courseId: string, lessonId: string, completed: boolean): Promise<ProgressSummary> {
    const { data } = await httpClient.put<ProgressSummary>(
      `/enrollments/course/${courseId}/lessons/${lessonId}/progress`,
      { completed },
    );
    return data;
  },
};
