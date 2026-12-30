package com.wtn.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests all 5 REST endpoints for Exercise 01.
 */
@WebMvcTest(StudentController.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testCrudEndpoints() throws Exception {
        // 1. GET /students
        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").exists());

        // 2. POST /students
        String payload = """
                {
                  "studentId": 201,
                  "studentName": "Meera",
                  "department": "IT",
                  "email": "meera@example.com",
                  "marks": 95
                }
                """;
        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentName").value("Meera"));

        // 3. GET /students/{id}
        mockMvc.perform(get("/students/201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department").value("IT"));

        // 4. PUT /students/{id}
        String updatePayload = """
                {
                  "studentName": "Meera Updated",
                  "department": "CSE",
                  "email": "meera@example.com",
                  "marks": 98
                }
                """;
        mockMvc.perform(put("/students/201")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marks").value(98));

        // 5. DELETE /students/{id}
        mockMvc.perform(delete("/students/201"))
                .andExpect(status().isNoContent());

        // Verify deleted
        mockMvc.perform(get("/students/201"))
                .andExpect(status().isNotFound());
    }
}
