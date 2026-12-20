package pl.matematykapodstawowka.statistics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class PublicStatisticsApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    void shouldReturnPublicCurriculumStatistics() throws Exception {
        mockMvc.perform(get("/api/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grades").value(8))
                .andExpect(jsonPath("$.topics").isNumber())
                .andExpect(jsonPath("$.lessons").isNumber())
                .andExpect(jsonPath("$.exercises").isNumber());
    }

    @Test
    void shouldReturnCompleteSeoIndex() throws Exception {
        mockMvc.perform(get("/api/seo/index"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grades.length()").value(8))
                .andExpect(jsonPath("$.topics.length()").value(68))
                .andExpect(jsonPath("$.lessons.length()").value(294))
                .andExpect(jsonPath("$.topics[0].id").isNotEmpty())
                .andExpect(jsonPath("$.lessons[0].title").isNotEmpty())
                .andExpect(jsonPath("$.lessons[0].topicId").isNotEmpty());
    }

    @Test
    void shouldExposeOnlyAnonymousHealthSummary() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isNotFound());
    }
}
