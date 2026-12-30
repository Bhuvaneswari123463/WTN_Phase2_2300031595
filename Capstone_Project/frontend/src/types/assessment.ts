export type AssessmentStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type SubmissionStatus = 'SUBMITTED' | 'LATE_SUBMITTED' | 'GRADED' | 'RETURNED_FOR_REVISION';
export type QuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE';
export type ReviewPolicy = 'AFTER_SUBMISSION' | 'AFTER_PASS' | 'NONE';
export type AttemptStatus = 'IN_PROGRESS' | 'SUBMITTED' | 'EXPIRED';

export interface FileAttachment {
  id: string;
  fileId: string;
  title: string;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  createdAt: string;
}

export interface Assignment {
  id: string;
  courseId: string;
  sectionId: string | null;
  instructorId: string;
  title: string;
  description: string | null;
  instructions: string;
  maxMarks: number;
  passingMarks: number;
  dueAt: string | null;
  lateSubmissionAllowed: boolean;
  requiredForCompletion: boolean;
  allowedFormats: string;
  maxAttempts: number;
  status: AssessmentStatus;
  versionNumber: number;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
  attachments: FileAttachment[];
  submissionCount: number;
  pendingGradingCount: number;
  passedCount: number;
}

export interface GradeRecord {
  id: string;
  marks: number;
  maxMarks: number;
  percentage: number;
  passed: boolean;
  feedback: string | null;
  gradedBy: string;
  gradedByRole: string;
  createdAt: string;
}

export interface SubmissionHistoryItem {
  id: string;
  fromStatus: string | null;
  toStatus: string;
  actorId: string;
  actorRole: string;
  note: string | null;
  createdAt: string;
}

export interface AssignmentSubmission {
  id: string;
  assignmentId: string;
  assignmentTitle: string;
  courseId: string;
  studentId: string;
  studentName: string;
  attemptNumber: number;
  textAnswer: string | null;
  status: SubmissionStatus;
  late: boolean;
  marks: number | null;
  maxMarks: number;
  passingMarks: number;
  percentage: number | null;
  passed: boolean | null;
  feedback: string | null;
  gradedBy: string | null;
  gradedAt: string | null;
  submittedAt: string;
  updatedAt: string;
  attachments: FileAttachment[];
  gradeHistory: GradeRecord[];
  statusHistory: SubmissionHistoryItem[];
}

export interface MyAssignmentSummary {
  assignmentId: string;
  courseId: string;
  title: string;
  maxMarks: number;
  passingMarks: number;
  dueAt: string | null;
  requiredForCompletion: boolean;
  maxAttempts: number;
  usedAttempts: number;
  passed: boolean;
  latestStatus: SubmissionStatus | null;
  latestMarks: number | null;
  latestPercentage: number | null;
  latestSubmissionId: string | null;
  canSubmit: boolean;
}

export interface QuestionOption {
  id: string;
  optionText: string;
  correct: boolean;
  position: number;
}

export interface QuizQuestion {
  id: string;
  quizId: string;
  questionText: string;
  questionType: QuestionType;
  marks: number;
  explanation: string | null;
  position: number;
  options: QuestionOption[];
}

export interface Quiz {
  id: string;
  courseId: string;
  sectionId: string | null;
  instructorId: string;
  title: string;
  description: string | null;
  instructions: string | null;
  durationMinutes: number;
  passingPercentage: number;
  maxAttempts: number;
  requiredForCompletion: boolean;
  randomizeQuestions: boolean;
  randomizeOptions: boolean;
  reviewPolicy: ReviewPolicy;
  status: AssessmentStatus;
  currentVersionNumber: number;
  questionCount: number;
  totalMarks: number;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
  questions: QuizQuestion[];
}

export interface AttemptOption {
  id: string;
  optionText: string;
}

export interface AttemptQuestion {
  id: string;
  questionText: string;
  questionType: QuestionType;
  marks: number;
  options: AttemptOption[];
  selectedOptionIds: string[];
  flaggedForReview: boolean;
}

export interface QuizAttemptView {
  attemptId: string;
  quizId: string;
  quizTitle: string;
  instructions: string | null;
  courseId: string;
  attemptNumber: number;
  maxAttempts: number;
  status: AttemptStatus;
  durationMinutes: number;
  totalMarks: number;
  passingPercentage: number;
  startedAt: string;
  expiresAt: string;
  serverNow: string;
  remainingSeconds: number;
  questions: AttemptQuestion[];
}

export interface QuizResultQuestionReview {
  questionId: string;
  questionText: string;
  questionType: QuestionType;
  marks: number;
  awardedMarks: number;
  correct: boolean;
  selectedOptionIds: string[];
  correctOptionIds: string[];
  explanation: string | null;
}

export interface QuizAttemptResult {
  attemptId: string;
  quizId: string;
  quizTitle: string;
  courseId: string;
  attemptNumber: number;
  maxAttempts: number;
  remainingAttempts: number;
  status: AttemptStatus;
  autoSubmitted: boolean;
  obtainedMarks: number;
  totalMarks: number;
  percentage: number;
  passingPercentage: number;
  passed: boolean;
  reviewPolicy: ReviewPolicy;
  reviewAllowed: boolean;
  startedAt: string;
  submittedAt: string;
  questionReviews: QuizResultQuestionReview[];
}

export interface QuizAttemptSummary {
  attemptId: string;
  attemptNumber: number;
  status: AttemptStatus;
  autoSubmitted: boolean;
  obtainedMarks: number | null;
  totalMarks: number;
  percentage: number | null;
  passed: boolean | null;
  startedAt: string;
  expiresAt: string;
  submittedAt: string | null;
}

export interface QuizAnalytics {
  quizId: string;
  totalAttempts: number;
  completedAttempts: number;
  uniqueStudents: number;
  passedStudents: number;
  passRatePercentage: number;
  averageScorePercentage: number;
  highestScorePercentage: number;
}

export interface AssessmentProgressItem {
  assessmentId: string;
  assessmentType: 'ASSIGNMENT' | 'QUIZ';
  title: string;
  requiredForCompletion: boolean;
  status: string;
  passed: boolean;
  scorePercentage: number | null;
  bestScorePercentage: number | null;
  attemptCount: number;
  passedAt: string | null;
}
