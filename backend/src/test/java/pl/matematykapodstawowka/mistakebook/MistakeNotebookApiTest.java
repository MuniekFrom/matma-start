package pl.matematykapodstawowka.mistakebook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MistakeNotebookApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldSaveExplainResolveAndReopenMistake() throws Exception {
        mockMvc.perform(get("/api/mistake-notebook"))
                .andExpect(status().isUnauthorized());

        registerUser();
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "zeszyt_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answer": "999",
                                  "attemptNumber": 1,
                                  "hintUsed": false,
                                  "solutionRevealed": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false));

        MvcResult notebook = mockMvc.perform(get("/api/mistake-notebook?status=ACTIVE")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeCount").value(1))
                .andExpect(jsonPath("$.resolvedCount").value(0))
                .andExpect(jsonPath("$.totalMistakes").value(1))
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].exerciseId").value("e7-eq-4"))
                .andExpect(jsonPath("$.entries[0].submittedAnswer").value("999"))
                .andExpect(jsonPath("$.entries[0].correctAnswer").value("6"))
                .andExpect(jsonPath("$.entries[0].mistakeExplanation").isNotEmpty())
                .andExpect(jsonPath("$.entries[0].solutionExplanation").isNotEmpty())
                .andExpect(jsonPath("$.entries[0].similarExerciseId").isNotEmpty())
                .andReturn();

        Matcher idMatcher = Pattern.compile("\"id\":(\\d+)").matcher(
                notebook.getResponse().getContentAsString()
        );
        idMatcher.find();
        long entryId = Long.parseLong(idMatcher.group(1));

        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answer": "6",
                                  "attemptNumber": 2,
                                  "hintUsed": true,
                                  "solutionRevealed": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true));

        mockMvc.perform(post("/api/mistake-notebook/{entryId}/resolve", entryId)
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionExerciseId\":\"e7-eq-4\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/mistake-notebook?status=RESOLVED").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeCount").value(0))
                .andExpect(jsonPath("$.resolvedCount").value(1))
                .andExpect(jsonPath("$.recoveryRate").value(100))
                .andExpect(jsonPath("$.entries[0].resolved").value(true));

        mockMvc.perform(get("/api/points").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[?(@.type == 'MISTAKE_CORRECTED')].points").value(org.hamcrest.Matchers.hasItem(40)))
                .andExpect(jsonPath("$.history[?(@.type == 'MISTAKE_CORRECTED')].title").value(org.hamcrest.Matchers.hasItem("Błąd poprawiony")));

        mockMvc.perform(post("/api/mistake-notebook/{entryId}/reopen", entryId)
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answer": "6",
                                  "attemptNumber": 2,
                                  "hintUsed": true,
                                  "solutionRevealed": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true));

        mockMvc.perform(get("/api/mistake-notebook?status=ACTIVE").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeCount").value(0))
                .andExpect(jsonPath("$.entries.length()").value(0));
    }

    private void registerUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "zeszyt@example.pl",
                                  "nickname": "zeszyt_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 7
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
