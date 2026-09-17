package pl.matematykapodstawowka.minigame;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MinigameApiTest {
    @Autowired private WebApplicationContext applicationContext;
    @Autowired private ObjectMapper mapper;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test
    void verifiesProofBeforePersistingAndDoesNotDoubleCountReplays() throws Exception {
        mockMvc.perform(post("/api/minigames/MATH_SHOP/complete").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"answers\":[\"27\",\"16\"]}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"minigry@example.pl","nickname":"minigry_uczen",
                                 "password":"Bezpieczne123!!","gradeNumber":4}
                                """))
                .andExpect(status().isCreated());
        MvcResult login = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("identifier", "minigry_uczen").param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        JsonNode shop = mapper.readTree(mockMvc.perform(get("/api/minigames/MATH_SHOP/rounds")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode runner = mapper.readTree(mockMvc.perform(get("/api/minigames/NUMBER_RUNNER/rounds")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        complete(session, "MATH_SHOP", "{}").andExpect(status().isBadRequest());
        complete(session, "MATH_SHOP", "{\"answers\":[\"27\",\"17\"]}").andExpect(status().isBadRequest());
        complete(session, "UNKNOWN", "{\"answers\":[]}").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/achievements").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.earnedCount").value(0));

        complete(session, "MATH_SHOP", proof(shop))
                .andExpect(status().isOk()).andExpect(jsonPath("$.newlyCompleted").value(true))
                .andExpect(jsonPath("$.completedGames").value(1));
        complete(session, "MATH_SHOP", proof(shop))
                .andExpect(status().isOk()).andExpect(jsonPath("$.newlyCompleted").value(false))
                .andExpect(jsonPath("$.completedGames").value(1));
        complete(session, "NUMBER_RUNNER", proof(runner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completedGames").value(2));
        mockMvc.perform(get("/api/achievements").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.earnedCount").value(2));
    }

    private String proof(JsonNode rounds) throws Exception {
        java.util.List<String> answers = new java.util.ArrayList<>();
        for (JsonNode round : rounds) answers.add(round.get("id").asText() + "|" + round.get("answer").asText());
        return mapper.writeValueAsString(java.util.Map.of("answers", answers));
    }

    private org.springframework.test.web.servlet.ResultActions complete(MockHttpSession session, String game, String body) throws Exception {
        return mockMvc.perform(post("/api/minigames/" + game + "/complete").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
