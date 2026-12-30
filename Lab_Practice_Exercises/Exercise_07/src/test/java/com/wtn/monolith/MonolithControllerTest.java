package com.wtn.monolith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MonolithControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testAllFourModules() throws Exception {
        mockMvc.perform(post("/api/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CSE\",\"name\":\"Computer Science\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ananya\",\"departmentCode\":\"CSE\",\"email\":\"a@example.com\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Spring Boot\",\"credits\":4}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/marks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":1,\"courseId\":1,\"score\":92}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Ananya"));
        mockMvc.perform(get("/api/courses")).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Spring Boot"));
        mockMvc.perform(get("/api/marks")).andExpect(status().isOk()).andExpect(jsonPath("$[0].score").value(92));
        mockMvc.perform(get("/api/departments")).andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("CSE"));
    }
}
