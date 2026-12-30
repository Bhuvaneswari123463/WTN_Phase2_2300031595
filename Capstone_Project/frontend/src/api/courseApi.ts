import { httpClient } from './httpClient';
import type {
  Category,
  CategoryPayload,
  Course,
  CourseDifficulty,
  CoursePage,
  CoursePayload,
  CourseSection,
  CourseStatus,
  PublicationHistoryItem,
  PublicationReadiness,
  SectionPayload,
} from '../types/course';

export const courseApi = {
  async listCategories(includeInactive = false): Promise<Category[]> {
    const { data } = await httpClient.get<Category[]>('/courses/categories', {
      params: includeInactive ? { includeInactive: true } : undefined,
    });
    return data;
  },

  async createCategory(payload: CategoryPayload): Promise<Category> {
    const { data } = await httpClient.post<Category>('/courses/categories', payload);
    return data;
  },

  async updateCategory(categoryId: string, payload: CategoryPayload): Promise<Category> {
    const { data } = await httpClient.put<Category>(`/courses/categories/${categoryId}`, payload);
    return data;
  },

  async deleteCategory(categoryId: string): Promise<void> {
    await httpClient.delete(`/courses/categories/${categoryId}`);
  },

  async searchCatalog(params: {
    q?: string;
    categoryId?: string;
    difficulty?: CourseDifficulty | '';
    page?: number;
    size?: number;
    sort?: string;
  }): Promise<CoursePage> {
    const clean: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 12,
      sort: params.sort || 'publishedAt,desc',
    };
    if (params.q?.trim()) clean.q = params.q.trim();
    if (params.categoryId) clean.categoryId = params.categoryId;
    if (params.difficulty) clean.difficulty = params.difficulty;
    const { data } = await httpClient.get<CoursePage>('/courses', { params: clean });
    return data;
  },

  async listInstructorCourses(params: {
    status?: CourseStatus | '';
    q?: string;
    page?: number;
    size?: number;
  }): Promise<CoursePage> {
    const clean: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 12,
      sort: 'updatedAt,desc',
    };
    if (params.status) clean.status = params.status;
    if (params.q?.trim()) clean.q = params.q.trim();
    const { data } = await httpClient.get<CoursePage>('/courses/instructor/me', { params: clean });
    return data;
  },

  async listAdminCourses(params: {
    status?: CourseStatus | '';
    categoryId?: string;
    difficulty?: CourseDifficulty | '';
    q?: string;
    page?: number;
    size?: number;
  }): Promise<CoursePage> {
    const clean: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 15,
      sort: 'updatedAt,desc',
    };
    if (params.status) clean.status = params.status;
    if (params.categoryId) clean.categoryId = params.categoryId;
    if (params.difficulty) clean.difficulty = params.difficulty;
    if (params.q?.trim()) clean.q = params.q.trim();
    const { data } = await httpClient.get<CoursePage>('/courses/admin', { params: clean });
    return data;
  },

  async getCourseDetail(idOrSlug: string): Promise<Course> {
    const { data } = await httpClient.get<Course>(`/courses/${idOrSlug}`);
    return data;
  },

  async createCourse(payload: CoursePayload): Promise<Course> {
    const { data } = await httpClient.post<Course>('/courses', payload);
    return data;
  },

  async updateCourse(courseId: string, payload: CoursePayload): Promise<Course> {
    const { data } = await httpClient.put<Course>(`/courses/${courseId}`, payload);
    return data;
  },

  async deleteDraftCourse(courseId: string): Promise<void> {
    await httpClient.delete(`/courses/${courseId}`);
  },

  async getReadiness(courseId: string): Promise<PublicationReadiness> {
    const { data } = await httpClient.get<PublicationReadiness>(`/courses/${courseId}/readiness`);
    return data;
  },

  async publishCourse(courseId: string): Promise<Course> {
    const { data } = await httpClient.post<Course>(`/courses/${courseId}/publish`);
    return data;
  },

  async archiveCourse(courseId: string): Promise<Course> {
    const { data } = await httpClient.post<Course>(`/courses/${courseId}/archive`);
    return data;
  },

  async moderateCourse(courseId: string, status: CourseStatus, note?: string): Promise<Course> {
    const { data } = await httpClient.patch<Course>(`/courses/admin/${courseId}/moderate`, {
      status,
      note: note?.trim() || undefined,
    });
    return data;
  },

  async getHistory(courseId: string): Promise<PublicationHistoryItem[]> {
    const { data } = await httpClient.get<PublicationHistoryItem[]>(`/courses/${courseId}/history`);
    return data;
  },

  async addSection(courseId: string, payload: SectionPayload): Promise<CourseSection> {
    const { data } = await httpClient.post<CourseSection>(`/courses/${courseId}/sections`, payload);
    return data;
  },

  async updateSection(courseId: string, sectionId: string, payload: SectionPayload): Promise<CourseSection> {
    const { data } = await httpClient.put<CourseSection>(
      `/courses/${courseId}/sections/${sectionId}`,
      payload,
    );
    return data;
  },

  async deleteSection(courseId: string, sectionId: string): Promise<void> {
    await httpClient.delete(`/courses/${courseId}/sections/${sectionId}`);
  },

  async reorderSections(courseId: string, sectionIds: string[]): Promise<CourseSection[]> {
    const { data } = await httpClient.put<CourseSection[]>(
      `/courses/${courseId}/sections/reorder`,
      { sectionIds },
    );
    return data;
  },
};
