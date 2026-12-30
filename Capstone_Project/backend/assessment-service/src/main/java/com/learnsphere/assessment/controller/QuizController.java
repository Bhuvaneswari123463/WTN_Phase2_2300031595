package com.learnsphere.assessment.controller;

import com.learnsphere.assessment.dto.request.AssessmentRequests.QuestionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.QuizRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.ReorderQuestionsRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.SaveAnswersRequest;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuestionResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAnalyticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptResultResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptSummaryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptViewResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizResponse;
import com.learnsphere.assessment.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assessments")
@Tag(name = "Online Quizzes", description = "Quiz authoring, immutable published versions, timed attempts, and server-side auto-evaluation")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/quizzes")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "Create a draft quiz")
    public ResponseEntity<QuizResponse> create(@Valid @RequestBody QuizRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizService.createQuiz(auth.getName(), role(auth), request));
    }

    @GetMapping("/quizzes/{quizId}")
    public ResponseEntity<QuizResponse> get(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.ok(quizService.getQuiz(quizId, auth.getName(), role(auth)));
    }

    @PutMapping("/quizzes/{quizId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuizResponse> update(
            @PathVariable String quizId, @Valid @RequestBody QuizRequest request, Authentication auth) {
        return ResponseEntity.ok(quizService.updateQuiz(quizId, auth.getName(), role(auth), request));
    }

    @GetMapping("/courses/{courseId}/quizzes")
    public ResponseEntity<List<QuizResponse>> listByCourse(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(quizService.listCourseQuizzes(courseId, auth.getName(), role(auth)));
    }

    @PostMapping("/quizzes/{quizId}/questions")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuestionResponse> addQuestion(
            @PathVariable String quizId, @Valid @RequestBody QuestionRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizService.addQuestion(quizId, auth.getName(), role(auth), request));
    }

    @PutMapping("/questions/{questionId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable String questionId, @Valid @RequestBody QuestionRequest request, Authentication auth) {
        return ResponseEntity.ok(quizService.updateQuestion(questionId, auth.getName(), role(auth), request));
    }

    @DeleteMapping("/questions/{questionId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<Void> deleteQuestion(@PathVariable String questionId, Authentication auth) {
        quizService.deleteQuestion(questionId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/quizzes/{quizId}/questions/reorder")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<List<QuestionResponse>> reorderQuestions(
            @PathVariable String quizId, @Valid @RequestBody ReorderQuestionsRequest request, Authentication auth) {
        return ResponseEntity.ok(quizService.reorderQuestions(quizId, auth.getName(), role(auth), request));
    }

    @PatchMapping("/quizzes/{quizId}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuizResponse> publish(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.ok(quizService.publishQuiz(quizId, auth.getName(), role(auth)));
    }

    @PatchMapping("/quizzes/{quizId}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuizResponse> archive(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.ok(quizService.archiveQuiz(quizId, auth.getName(), role(auth)));
    }

    @PostMapping("/quizzes/{quizId}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<QuizAttemptViewResponse> startAttempt(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.startAttempt(quizId, auth.getName()));
    }

    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<QuizAttemptViewResponse> getAttempt(@PathVariable String attemptId, Authentication auth) {
        return ResponseEntity.ok(quizService.getAttempt(attemptId, auth.getName(), role(auth)));
    }

    @PutMapping("/attempts/{attemptId}/answers")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<QuizAttemptViewResponse> saveAnswers(
            @PathVariable String attemptId, @Valid @RequestBody SaveAnswersRequest request, Authentication auth) {
        return ResponseEntity.ok(quizService.saveAnswers(attemptId, auth.getName(), request));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<QuizAttemptResultResponse> submitAttempt(@PathVariable String attemptId, Authentication auth) {
        return ResponseEntity.ok(quizService.submitAttempt(attemptId, auth.getName()));
    }

    @GetMapping("/attempts/{attemptId}/result")
    public ResponseEntity<QuizAttemptResultResponse> getAttemptResult(@PathVariable String attemptId, Authentication auth) {
        return ResponseEntity.ok(quizService.getAttemptResult(attemptId, auth.getName(), role(auth)));
    }

    @GetMapping("/quizzes/{quizId}/my-attempts")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<QuizAttemptSummaryResponse>> myAttempts(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.ok(quizService.getMyAttempts(quizId, auth.getName()));
    }

    @GetMapping("/quizzes/{quizId}/analytics")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<QuizAnalyticsResponse> analytics(@PathVariable String quizId, Authentication auth) {
        return ResponseEntity.ok(quizService.getQuizAnalytics(quizId, auth.getName(), role(auth)));
    }

    private String role(Authentication auth) {
        if (auth == null) return "";
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
