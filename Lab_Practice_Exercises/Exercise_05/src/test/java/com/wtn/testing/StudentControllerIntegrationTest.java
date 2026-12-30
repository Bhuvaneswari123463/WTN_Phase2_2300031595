package com.wtn.testing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for REST endpoints using MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StudentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testCreateRetrieveAndDeleteEndpoint() throws Exception {
        String payload = """
                {
                  "studentName": "Ravi",
                  "department": "ECE",
                  "email": "ravi@example.com",
                  "marks": 85
                }
                """;

        mockMvc.perform(post("/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(1));

        mockMvc.perform(get("/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Ravi"));

        mockMvc.perform(delete("/students/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/students/1"))
                .andExpect(status().isNotFound());
    }
}
