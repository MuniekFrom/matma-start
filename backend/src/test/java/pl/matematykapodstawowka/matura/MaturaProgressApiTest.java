package pl.matematykapodstawowka.matura;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MaturaProgressApiTest {
    @Autowired private WebApplicationContext applicationContext;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test
    void storesProgressForCurrentUserAndRejectsAnonymousWrites() throws Exception {
        mockMvc.perform(get("/api/matura/progress")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/matura/progress").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stateJson\":\"{}\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"matura@example.pl","nickname":"matura_uczen",
                                 "password":"Bezpieczne123!!","gradeNumber":8}
                                """))
                .andExpect(status().isCreated());
        var login = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("identifier", "matura_uczen").param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/matura/progress").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stateJson").value("{}"));
        mockMvc.perform(put("/api/matura/progress").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stateJson\":\"{\\\"level\\\":\\\"podstawa\\\"}\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateJson").value("{\"level\":\"podstawa\"}"));
        mockMvc.perform(get("/api/matura/progress").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateJson").value("{\"level\":\"podstawa\"}"));
    }
}
