package com.learnsphere.assessment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.assessment.controller.AssignmentController;
import com.learnsphere.assessment.controller.QuizController;
import com.learnsphere.assessment.security.JwtAuthenticationFilter;
import com.learnsphere.assessment.security.SecurityConfig;
import com.learnsphere.assessment.service.AssessmentStorageService;
import com.learnsphere.assessment.service.AssignmentService;
import com.learnsphere.assessment.service.QuizService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AssignmentController.class, QuizController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "learnsphere.security.jwt.secret=dGhpc2lzYXRlc3RzZWNyZXRrZXlmb3JsZWFybnNwaGVyZWp3dGF1dGgyNTY=",
        "learnsphere.security.jwt.issuer=learnsphere-auth",
        "learnsphere.security.jwt.audience=learnsphere-api"
})
class AssessmentSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AssignmentService assignmentService;
    @MockitoBean AssessmentStorageService storageService;
    @MockitoBean QuizService quizService;

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(post("/api/assessments/assignments")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "stu-1", roles = "STUDENT")
    void studentCannotCreateOrGradeAssignmentsOrCreateQuizzes() throws Exception {
        String validAssign = "{\"courseId\":\"c1\",\"title\":\"A\",\"instructions\":\"Do\",\"maxMarks\":100,\"passingMarks\":50}";
        String validQuiz = "{\"courseId\":\"c1\",\"title\":\"Q\"}";
        mockMvc.perform(post("/api/assessments/assignments")
                .contentType(MediaType.APPLICATION_JSON).content(validAssign))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/assessments/submissions/s1/grade")
                .contentType(MediaType.APPLICATION_JSON).content("{\"marks\":90}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/assessments/quizzes")
                .contentType(MediaType.APPLICATION_JSON).content(validQuiz))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "inst-1", roles = "INSTRUCTOR")
    void instructorCannotSubmitStudentAssignmentOrStartStudentQuiz() throws Exception {
        mockMvc.perform(post("/api/assessments/assignments/a1/submit")
                .contentType(MediaType.APPLICATION_JSON).content("{\"textAnswer\":\"cheat\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/assessments/quizzes/q1/start"))
                .andExpect(status().isForbidden());
    }
}
