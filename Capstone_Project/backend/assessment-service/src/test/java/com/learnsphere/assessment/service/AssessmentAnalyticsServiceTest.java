package com.learnsphere.assessment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.InstructorAssessmentAnalyticsResponse;
import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.Assignment;
import com.learnsphere.assessment.entity.AssignmentSubmission;
import com.learnsphere.assessment.entity.Quiz;
import com.learnsphere.assessment.entity.QuizAttempt;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.AssignmentRepository;
import com.learnsphere.assessment.repository.AssignmentSubmissionRepository;
import com.learnsphere.assessment.repository.QuizAttemptRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AssessmentAnalyticsServiceTest {

    @Test
    void computesRatesEnforcesOwnershipAndNeutralizesCsv() {
        AssignmentRepository aRepo = mock(AssignmentRepository.class);
        AssignmentSubmissionRepository sRepo = mock(AssignmentSubmissionRepository.class);
        QuizRepository qRepo = mock(QuizRepository.class);
        QuizAttemptRepository qaRepo = mock(QuizAttemptRepository.class);

        Assignment a = new Assignment();
        a.setId("a1"); a.setCourseId("c1"); a.setInstructorId("i1"); a.setTitle("Lab 1");
        AssignmentSubmission s = new AssignmentSubmission();
        s.setAssignment(a); s.setCourseId("c1"); s.setStudentId("s1"); s.setAttemptNumber(1);
        s.setStatus(SubmissionStatus.GRADED); s.setPassed(true); s.setPercentage(new BigDecimal("90.00"));
        s.setSubmittedAt(Instant.parse("2026-12-20T12:00:00Z"));

        Quiz q = new Quiz();
        q.setId("q1"); q.setCourseId("c1"); q.setInstructorId("i1"); q.setTitle("@Quiz1");
        QuizAttempt qa = new QuizAttempt();
        qa.setQuiz(q); qa.setCourseId("c1"); qa.setStudentId("s1"); qa.setAttemptNumber(1);
        qa.setStatus(AttemptStatus.SUBMITTED); qa.setPassed(true); qa.setPercentage(new BigDecimal("80.00"));
        qa.setStartedAt(Instant.parse("2026-12-20T12:00:00Z"));
        qa.setSubmittedAt(Instant.parse("2026-12-20T12:15:00Z"));

        when(aRepo.findAll()).thenReturn(List.of(a));
        when(sRepo.findAll()).thenReturn(List.of(s));
        when(qRepo.findAll()).thenReturn(List.of(q));
        when(qaRepo.findAll()).thenReturn(List.of(qa));

        AssessmentAnalyticsService svc = new AssessmentAnalyticsService(aRepo, sRepo, qRepo, qaRepo);
        InstructorAssessmentAnalyticsResponse inst = svc.getInstructorAnalytics("i1", "c1", null, null);
        assertEquals(new BigDecimal("100.00"), inst.assignmentPassRate());
        assertEquals(new BigDecimal("100.00"), inst.quizPassRate());
        assertEquals(new BigDecimal("80.00"), inst.averageQuizScore());

        String csv = svc.exportCsv("instructor", "i1", "INSTRUCTOR", "c1", null, null);
        assertTrue(csv.contains("'@Quiz1"));

        assertThrows(AssessmentException.class, () -> svc.getInstructorAnalytics("i2", "c1", null, null));
        assertThrows(AssessmentException.class, () -> svc.exportCsv("admin", "s1", "STUDENT", null, null, null));
        assertThrows(AssessmentException.class, () -> svc.getAdminAnalytics(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)));
    }
}
