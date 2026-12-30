package com.learnsphere.assessment.entity;

public final class AssessmentEnums {
    private AssessmentEnums() {}

    public enum AssessmentStatus { DRAFT, PUBLISHED, ARCHIVED }
    public enum FileScope { ASSIGNMENT_ATTACHMENT, SUBMISSION_ATTACHMENT }
    public enum SubmissionStatus { SUBMITTED, LATE_SUBMITTED, GRADED, RETURNED_FOR_REVISION }
    public enum SyncType { COURSE_REQUIREMENTS, STUDENT_STATUS }
    public enum QuestionType { SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE }
    public enum ReviewPolicy { AFTER_SUBMISSION, AFTER_PASS, NONE }
    public enum AttemptStatus { IN_PROGRESS, SUBMITTED, EXPIRED }
}
