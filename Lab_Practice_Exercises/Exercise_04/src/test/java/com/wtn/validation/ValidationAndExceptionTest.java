package com.wtn.validation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests validation rules and custom global exception handling.
 */
@WebMvcTest({StudentController.class, GlobalExceptionHandler.class})
class ValidationAndExceptionTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testNotFoundValidationAndDuplicate() throws Exception {
        // 1. StudentNotFoundException -> 404
        mockMvc.perform(get("/students/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Student 999 not found"));

        // 2. Validation failure (empty name, invalid email, marks > 100) -> 400
        String invalidPayload = """
                {
                  "studentName": "",
                  "department": "CSE",
                  "email": "not-an-email",
                  "marks": 120
                }
                """;
        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.studentName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.marks").exists());

        // 3. Valid student -> 201
        String validPayload = """
                {
                  "studentId": 10,
                  "studentName": "Ananya",
                  "department": "CSE",
                  "email": "ananya@example.com",
                  "marks": 92
                }
                """;
        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isCreated());

        // 4. DuplicateStudentException -> 409
        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isConflict());
    }
}
