package com.learnsphere.assessment.service;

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
import java.util.List;

public interface QuizService {

    QuizResponse createQuiz(String actorId, String actorRole, QuizRequest request);
    QuizResponse updateQuiz(String quizId, String actorId, String actorRole, QuizRequest request);
    QuizResponse getQuiz(String quizId, String actorId, String actorRole);
    List<QuizResponse> listCourseQuizzes(String courseId, String actorId, String actorRole);
    QuestionResponse addQuestion(String quizId, String actorId, String actorRole, QuestionRequest request);
    QuestionResponse updateQuestion(String questionId, String actorId, String actorRole, QuestionRequest request);
    void deleteQuestion(String questionId, String actorId, String actorRole);
    List<QuestionResponse> reorderQuestions(String quizId, String actorId, String actorRole, ReorderQuestionsRequest request);
    QuizResponse publishQuiz(String quizId, String actorId, String actorRole);
    QuizResponse archiveQuiz(String quizId, String actorId, String actorRole);

    QuizAttemptViewResponse startAttempt(String quizId, String studentId);
    QuizAttemptViewResponse getAttempt(String attemptId, String actorId, String actorRole);
    QuizAttemptViewResponse saveAnswers(String attemptId, String studentId, SaveAnswersRequest request);
    QuizAttemptResultResponse submitAttempt(String attemptId, String studentId);
    QuizAttemptResultResponse getAttemptResult(String attemptId, String actorId, String actorRole);
    List<QuizAttemptSummaryResponse> getMyAttempts(String quizId, String studentId);
    QuizAnalyticsResponse getQuizAnalytics(String quizId, String actorId, String actorRole);
}
