import { httpClient } from './httpClient';
import type {
  Assignment,
  AssignmentSubmission,
  FileAttachment,
  MyAssignmentSummary,
  QuestionType,
  Quiz,
  QuizAnalytics,
  QuizAttemptResult,
  QuizAttemptSummary,
  QuizAttemptView,
  ReviewPolicy,
} from '../types/assessment';

export interface PageResult<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  sort: string;
}

export const assessmentApi = {
  // Assignments
  createAssignment: async (payload: {
    courseId: string;
    sectionId?: string | null;
    title: string;
    description?: string;
    instructions: string;
    maxMarks: number;
    passingMarks: number;
    dueAt?: string | null;
    lateSubmissionAllowed?: boolean;
    requiredForCompletion?: boolean;
    allowedFormats?: string;
    maxAttempts?: number;
  }) => (await httpClient.post<Assignment>('/assessments/assignments', payload)).data,

  updateAssignment: async (assignmentId: string, payload: Record<string, unknown>) =>
    (await httpClient.put<Assignment>(`/assessments/assignments/${assignmentId}`, payload)).data,

  publishAssignment: async (assignmentId: string) =>
    (await httpClient.patch<Assignment>(`/assessments/assignments/${assignmentId}/publish`)).data,

  archiveAssignment: async (assignmentId: string) =>
    (await httpClient.patch<Assignment>(`/assessments/assignments/${assignmentId}/archive`)).data,

  deleteAssignment: async (assignmentId: string) => {
    await httpClient.delete(`/assessments/assignments/${assignmentId}`);
  },

  listCourseAssignments: async (courseId: string) =>
    (await httpClient.get<Assignment[]>(`/assessments/courses/${courseId}/assignments`)).data,

  listMyCourseAssignments: async (courseId: string) =>
    (await httpClient.get<MyAssignmentSummary[]>(`/assessments/courses/${courseId}/my-assignments`)).data,

  getAssignment: async (assignmentId: string) =>
    (await httpClient.get<Assignment>(`/assessments/assignments/${assignmentId}`)).data,

  uploadAssignmentAttachment: async (assignmentId: string, file: File, title?: string) => {
    const fd = new FormData();
    fd.append('file', file);
    if (title) fd.append('title', title);
    return (await httpClient.post<FileAttachment>(`/assessments/assignments/${assignmentId}/attachments`, fd)).data;
  },

  submitAssignment: async (assignmentId: string, textAnswer: string, files: File[]) => {
    const fd = new FormData();
    if (textAnswer.trim()) fd.append('textAnswer', textAnswer);
    files.forEach((f) => fd.append('files', f));
    return (await httpClient.post<AssignmentSubmission>(`/assessments/assignments/${assignmentId}/submit`, fd)).data;
  },

  getMySubmissions: async (assignmentId: string) =>
    (await httpClient.get<AssignmentSubmission[]>(`/assessments/assignments/${assignmentId}/my-submission`)).data,

  listSubmissions: async (assignmentId: string, params?: { status?: string; q?: string; page?: number; size?: number }) =>
    (await httpClient.get<PageResult<AssignmentSubmission>>(`/assessments/assignments/${assignmentId}/submissions`, { params })).data,

  gradeSubmission: async (submissionId: string, marks: number, feedback: string) =>
    (await httpClient.patch<AssignmentSubmission>(`/assessments/submissions/${submissionId}/grade`, { marks, feedback })).data,

  requestRevision: async (submissionId: string, feedback: string) =>
    (await httpClient.post<AssignmentSubmission>(`/assessments/submissions/${submissionId}/request-revision`, { feedback })).data,

  downloadFile: async (fileId: string, filename: string) => {
    const res = await httpClient.get(`/assessments/files/${fileId}/download`, { responseType: 'blob' });
    const url = URL.createObjectURL(res.data as Blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  },

  // Quizzes
  createQuiz: async (payload: {
    courseId: string;
    sectionId?: string | null;
    title: string;
    description?: string;
    instructions?: string;
    durationMinutes?: number;
    passingPercentage?: number;
    maxAttempts?: number;
    requiredForCompletion?: boolean;
    randomizeQuestions?: boolean;
    randomizeOptions?: boolean;
    reviewPolicy?: ReviewPolicy;
  }) => (await httpClient.post<Quiz>('/assessments/quizzes', payload)).data,

  listCourseQuizzes: async (courseId: string) =>
    (await httpClient.get<Quiz[]>(`/assessments/courses/${courseId}/quizzes`)).data,

  getQuiz: async (quizId: string) =>
    (await httpClient.get<Quiz>(`/assessments/quizzes/${quizId}`)).data,

  addQuestion: async (quizId: string, payload: {
    questionText: string;
    questionType: QuestionType;
    marks: number;
    explanation?: string;
    options: { optionText: string; correct: boolean }[];
  }) => (await httpClient.post(`/assessments/quizzes/${quizId}/questions`, payload)).data,

  deleteQuestion: async (questionId: string) => {
    await httpClient.delete(`/assessments/questions/${questionId}`);
  },

  publishQuiz: async (quizId: string) =>
    (await httpClient.patch<Quiz>(`/assessments/quizzes/${quizId}/publish`)).data,

  archiveQuiz: async (quizId: string) =>
    (await httpClient.patch<Quiz>(`/assessments/quizzes/${quizId}/archive`)).data,

  startQuizAttempt: async (quizId: string) =>
    (await httpClient.post<QuizAttemptView>(`/assessments/quizzes/${quizId}/start`)).data,

  getAttempt: async (attemptId: string) =>
    (await httpClient.get<QuizAttemptView>(`/assessments/attempts/${attemptId}`)).data,

  saveAnswers: async (attemptId: string, answers: { questionId: string; selectedOptionIds: string[]; flaggedForReview?: boolean }[]) =>
    (await httpClient.put<QuizAttemptView>(`/assessments/attempts/${attemptId}/answers`, { answers })).data,

  submitAttempt: async (attemptId: string) =>
    (await httpClient.post<QuizAttemptResult>(`/assessments/attempts/${attemptId}/submit`)).data,

  getAttemptResult: async (attemptId: string) =>
    (await httpClient.get<QuizAttemptResult>(`/assessments/attempts/${attemptId}/result`)).data,

  getMyAttempts: async (quizId: string) =>
    (await httpClient.get<QuizAttemptSummary[]>(`/assessments/quizzes/${quizId}/my-attempts`)).data,

  getQuizAnalytics: async (quizId: string) =>
    (await httpClient.get<QuizAnalytics>(`/assessments/quizzes/${quizId}/analytics`)).data,

  getInstructorStats: async () =>
    (await httpClient.get<{ pendingGradingCount: number; publishedAssignments: number; publishedQuizzes: number }>(
      '/assessments/instructor/statistics'
    )).data,
};
