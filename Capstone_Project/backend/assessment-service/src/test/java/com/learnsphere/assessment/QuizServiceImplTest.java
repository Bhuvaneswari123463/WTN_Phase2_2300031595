package com.learnsphere.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnsphere.assessment.client.CourseServiceClient;
import com.learnsphere.assessment.client.EnrollmentServiceClient;
import com.learnsphere.assessment.client.UserServiceClient;
import com.learnsphere.assessment.dto.request.AssessmentRequests.OptionInput;
import com.learnsphere.assessment.dto.request.AssessmentRequests.QuestionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.SaveAnswerItem;
import com.learnsphere.assessment.dto.request.AssessmentRequests.SaveAnswersRequest;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.QuestionType;
import com.learnsphere.assessment.entity.AssessmentEnums.ReviewPolicy;
import com.learnsphere.assessment.entity.Quiz;
import com.learnsphere.assessment.entity.QuizAttempt;
import com.learnsphere.assessment.entity.QuizAttemptAnswer;
import com.learnsphere.assessment.entity.QuizVersion;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.QuestionOptionRepository;
import com.learnsphere.assessment.repository.QuizAttemptAnswerRepository;
import com.learnsphere.assessment.repository.QuizAttemptRepository;
import com.learnsphere.assessment.repository.QuizQuestionRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import com.learnsphere.assessment.repository.QuizVersionRepository;
import com.learnsphere.assessment.service.AssessmentSyncCoordinator;
import com.learnsphere.assessment.service.impl.QuizServiceImpl;
import com.learnsphere.assessment.service.impl.QuizServiceImpl.SnapshotOption;
import com.learnsphere.assessment.service.impl.QuizServiceImpl.SnapshotQuestion;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuizServiceImplTest {

    @Mock QuizRepository quizRepo;
    @Mock QuizVersionRepository versionRepo;
    @Mock QuizQuestionRepository questionRepo;
    @Mock QuestionOptionRepository optionRepo;
    @Mock QuizAttemptRepository attemptRepo;
    @Mock QuizAttemptAnswerRepository answerRepo;
    @Mock AssessmentSyncCoordinator syncCoordinator;
    @Mock CourseServiceClient courseClient;
    @Mock EnrollmentServiceClient enrollmentClient;
    @Mock UserServiceClient userClient;

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private QuizServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new QuizServiceImpl(
                quizRepo, versionRepo, questionRepo, optionRepo, attemptRepo, answerRepo,
                syncCoordinator, courseClient, enrollmentClient, userClient, mapper);
    }

    @Test
    void rejectsInvalidQuestionConfigurations() {
        Quiz q = makeQuiz("q1", "c1", 2);
        when(quizRepo.findById("q1")).thenReturn(Optional.of(q));
        when(courseClient.checkOwnership("c1", "inst1")).thenReturn(new CourseServiceClient.CourseOwnershipDto("c1", "inst1", true));

        QuestionRequest badSingle = new QuestionRequest("Pick one", QuestionType.SINGLE_CHOICE,
                new BigDecimal("10"), null, List.of(new OptionInput("A", true), new OptionInput("B", true)));
        assertThatThrownBy(() -> service.addQuestion("q1", "inst1", "INSTRUCTOR", badSingle))
                .isInstanceOf(AssessmentException.class);

        QuestionRequest badTf = new QuestionRequest("TF?", QuestionType.TRUE_FALSE,
                new BigDecimal("5"), null, List.of(new OptionInput("T", true), new OptionInput("F", false), new OptionInput("Maybe", false)));
        assertThatThrownBy(() -> service.addQuestion("q1", "inst1", "INSTRUCTOR", badTf))
                .isInstanceOf(AssessmentException.class);
    }

    @Test
    void scoresSingleMultipleAndTrueFalseAndHidesAnswerKeysDuringAttempt() throws Exception {
        Quiz q = makeQuiz("q1", "c1", 2);
        List<SnapshotQuestion> snap = List.of(
                new SnapshotQuestion("qq1", "What is JVM?", QuestionType.SINGLE_CHOICE, new BigDecimal("10"), "Java Virtual Machine",
                        List.of(new SnapshotOption("o1", "Virtual Machine", true), new SnapshotOption("o2", "Compiler", false))),
                new SnapshotQuestion("qq2", "Select primitives", QuestionType.MULTIPLE_CHOICE, new BigDecimal("10"), "int and boolean",
                        List.of(new SnapshotOption("m1", "int", true), new SnapshotOption("m2", "boolean", true), new SnapshotOption("m3", "String", false))),
                new SnapshotQuestion("qq3", "Java is strongly typed?", QuestionType.TRUE_FALSE, new BigDecimal("10"), "Yes",
                        List.of(new SnapshotOption("t1", "True", true), new SnapshotOption("t2", "False", false)))
        );
        QuizVersion ver = new QuizVersion();
        ver.setId("v1");
        ver.setQuiz(q);
        ver.setVersionNumber(1);
        ver.setDurationMinutes(15);
        ver.setPassingPercentage(new BigDecimal("70.00"));
        ver.setTotalMarks(new BigDecimal("30.00"));
        ver.setSnapshotJson(mapper.writeValueAsString(snap));

        when(quizRepo.findById("q1")).thenReturn(Optional.of(q));
        when(enrollmentClient.checkEnrollment("stu1", "c1")).thenReturn(new EnrollmentServiceClient.EnrollmentCheckDto(true, "e1", "ACTIVE"));
        when(attemptRepo.findFirstByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc("q1", "stu1", AttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.empty());
        when(attemptRepo.countByQuizIdAndStudentId("q1", "stu1")).thenReturn(0L);
        when(versionRepo.findByQuizIdAndVersionNumber("q1", 1)).thenReturn(Optional.of(ver));
        when(userClient.getUser("stu1")).thenReturn(new UserServiceClient.InternalUserDto("stu1", "Aarav", "a@b.c", "STUDENT", "ACTIVE", null));
        when(attemptRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(answerRepo.findByAttemptId(any())).thenReturn(List.of());

        var view = service.startAttempt("q1", "stu1");
        // Verify DTO JSON NEVER leaks answer-key fields
        String viewJson = mapper.writeValueAsString(view);
        assertThat(viewJson).doesNotContain("isCorrect").doesNotContain("\"correct\"").doesNotContain("explanation");

        // Now simulate submitting 2/3 right (66.67% < 70% = FAIL)
        QuizAttempt att = new QuizAttempt();
        att.setId(view.attemptId());
        att.setQuiz(q);
        att.setQuizVersion(ver);
        att.setCourseId("c1");
        att.setStudentId("stu1");
        att.setAttemptNumber(1);
        att.setStatus(AttemptStatus.IN_PROGRESS);
        att.setQuestionOrderJson(mapper.writeValueAsString(List.of("qq1", "qq2", "qq3")));
        att.setOptionOrdersJson("{}");
        att.setTotalMarks(new BigDecimal("30.00"));
        att.setStartedAt(Instant.now());
        att.setExpiresAt(Instant.now().plus(Duration.ofMinutes(10)));

        QuizAttemptAnswer a1 = new QuizAttemptAnswer();
        a1.setQuestionId("qq1"); a1.setSelectedOptionIdsJson("[\"o1\"]");
        QuizAttemptAnswer a2 = new QuizAttemptAnswer();
        a2.setQuestionId("qq2"); a2.setSelectedOptionIdsJson("[\"m1\"]"); // incomplete multi-choice = 0
        QuizAttemptAnswer a3 = new QuizAttemptAnswer();
        a3.setQuestionId("qq3"); a3.setSelectedOptionIdsJson("[\"t1\"]");

        when(attemptRepo.findById(view.attemptId())).thenReturn(Optional.of(att));
        when(answerRepo.findByAttemptId(view.attemptId())).thenReturn(List.of(a1, a2, a3));
        when(attemptRepo.existsByQuizIdAndStudentIdAndPassedTrue("q1", "stu1")).thenReturn(false);
        when(attemptRepo.countByQuizIdAndStudentId("q1", "stu1")).thenReturn(1L);

        var res = service.submitAttempt(view.attemptId(), "stu1");
        assertThat(res.obtainedMarks()).isEqualByComparingTo("20.00");
        assertThat(res.percentage()).isEqualByComparingTo("66.67");
        assertThat(res.passed()).isFalse();
        verify(syncCoordinator).syncStudentStatus(eq("c1"), eq("stu1"), eq("q1"), eq("QUIZ"),
                eq("SUBMITTED"), eq(false), any(), eq(1), eq(null));
    }

    @Test
    void enforcesMaxAttemptsAndAutoSubmitsExpiredAttempts() throws Exception {
        Quiz q = makeQuiz("q1", "c1", 1);
        QuizVersion ver = new QuizVersion();
        ver.setId("v1"); ver.setQuiz(q); ver.setVersionNumber(1);
        ver.setDurationMinutes(10); ver.setPassingPercentage(new BigDecimal("70.00"));
        ver.setTotalMarks(new BigDecimal("10.00"));
        ver.setSnapshotJson(mapper.writeValueAsString(List.of(
                new SnapshotQuestion("qq1", "Q?", QuestionType.TRUE_FALSE, new BigDecimal("10"), null,
                        List.of(new SnapshotOption("t1", "True", true), new SnapshotOption("t2", "False", false))))));

        QuizAttempt expired = new QuizAttempt();
        expired.setId("att-exp"); expired.setQuiz(q); expired.setQuizVersion(ver);
        expired.setCourseId("c1"); expired.setStudentId("stu1"); expired.setAttemptNumber(1);
        expired.setStatus(AttemptStatus.IN_PROGRESS);
        expired.setStartedAt(Instant.now().minus(Duration.ofMinutes(20)));
        expired.setExpiresAt(Instant.now().minus(Duration.ofMinutes(5)));
        expired.setQuestionOrderJson("[\"qq1\"]"); expired.setOptionOrdersJson("{}");
        expired.setTotalMarks(new BigDecimal("10.00"));

        when(attemptRepo.findById("att-exp")).thenReturn(Optional.of(expired));
        when(answerRepo.findByAttemptId("att-exp")).thenReturn(List.of());
        when(attemptRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(attemptRepo.existsByQuizIdAndStudentIdAndPassedTrue("q1", "stu1")).thenReturn(false);
        when(attemptRepo.countByQuizIdAndStudentId("q1", "stu1")).thenReturn(1L);

        assertThatThrownBy(() -> service.saveAnswers("att-exp", "stu1",
                new SaveAnswersRequest(List.of(new SaveAnswerItem("qq1", List.of("t1"), false)))))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("automatically submitted");
        assertThat(expired.getStatus()).isEqualTo(AttemptStatus.EXPIRED);
        assertThat(expired.isAutoSubmitted()).isTrue();

        when(quizRepo.findById("q1")).thenReturn(Optional.of(q));
        when(enrollmentClient.checkEnrollment("stu1", "c1")).thenReturn(new EnrollmentServiceClient.EnrollmentCheckDto(true, "e1", "ACTIVE"));
        when(attemptRepo.findFirstByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc("q1", "stu1", AttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.startAttempt("q1", "stu1"))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("Maximum quiz attempts");
    }

    private Quiz makeQuiz(String id, String courseId, int maxAttempts) {
        Quiz q = new Quiz();
        q.setId(id); q.setCourseId(courseId); q.setInstructorId("inst1");
        q.setTitle("Java Quiz"); q.setDurationMinutes(15);
        q.setPassingPercentage(new BigDecimal("70.00"));
        q.setMaxAttempts(maxAttempts); q.setReviewPolicy(ReviewPolicy.AFTER_SUBMISSION);
        q.setStatus(AssessmentStatus.PUBLISHED); q.setCurrentVersionNumber(1);
        return q;
    }
}
