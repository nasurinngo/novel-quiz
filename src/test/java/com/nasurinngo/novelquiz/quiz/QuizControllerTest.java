package com.nasurinngo.novelquiz.quiz;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// 実際のサーバーは立てず、HTTP リクエストを疑似的に送って確かめる（MockMvc）
@SpringBootTest
@AutoConfigureMockMvc
class QuizControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    QuizTokenCodec tokenCodec;

    @Test
    void getQuiz_returnsOpeningAndFourChoicesWithoutAnswer() throws Exception {
        mockMvc.perform(get("/api/quiz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingText").isNotEmpty())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.hints.length()").value(2))
                .andExpect(jsonPath("$.choices.length()").value(4))
                .andExpect(jsonPath("$.choices[0].title").isNotEmpty())
                .andExpect(jsonPath("$.choices[0].authorName").isNotEmpty())
                .andExpect(jsonPath("$.answer").doesNotExist());
    }

    @Test
    void getQuiz_rejectsOutOfRangeDifficulty() throws Exception {
        mockMvc.perform(get("/api/quiz").param("difficulty", "4"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/quiz").param("difficulty", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getQuiz_acceptsExcludeList() throws Exception {
        mockMvc.perform(get("/api/quiz").param("exclude", "1,2,3"))
                .andExpect(status().isOk());
    }

    @Test
    void getQuiz_rejectsTooLongExcludeList() throws Exception {
        String ids = String.join(",", java.util.Collections.nCopies(101, "1"));

        mockMvc.perform(get("/api/quiz").param("exclude", ids))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postAnswer_correct() throws Exception {
        String token = tokenCodec.encode(1);

        mockMvc.perform(post("/api/quiz/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"workId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.answer.workId").value(1))
                .andExpect(jsonPath("$.slug").isNotEmpty())
                .andExpect(jsonPath("$.openingText").isNotEmpty())
                .andExpect(jsonPath("$.sourceUrl").isNotEmpty());
    }

    @Test
    void postAnswer_rejectsBrokenToken() throws Exception {
        mockMvc.perform(post("/api/quiz/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"broken\",\"workId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void postAnswer_rejectsMissingFields() throws Exception {
        mockMvc.perform(post("/api/quiz/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
