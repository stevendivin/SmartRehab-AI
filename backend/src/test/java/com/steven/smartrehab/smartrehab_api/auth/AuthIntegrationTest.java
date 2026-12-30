package com.steven.smartrehab.smartrehab_api.auth;

import com.jayway.jsonpath.JsonPath;
import com.steven.smartrehab.smartrehab_api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String REFRESH = "/api/v1/auth/refresh";
    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String ME = "/api/v1/me";
    private static final String PASSWORD = "motdepasse123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @BeforeEach
    void cleanDatabase() {
        refreshTokens.deleteAll();
        users.deleteAll();
    }

    @Test
    void register_createsAccountWithHashedPasswordAndLowercaseEmail() throws Exception {
        mvc.perform(post(REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Jean@Example.com", PASSWORD, "PATIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("jean@example.com"))
                .andExpect(jsonPath("$.user.role").value("PATIENT"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());

        String hash = users.findByEmail("jean@example.com").orElseThrow().getPasswordHash();
        assertThat(hash).startsWith("$2").isNotEqualTo(PASSWORD);
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        registerAndGetBody("jean@example.com");

        mvc.perform(post(REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("JEAN@example.com", PASSWORD, "PATIENT")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        mvc.perform(post(REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("a@example.com", "court", "PATIENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void login_wrongPasswordAndUnknownEmail_giveTheSameError() throws Exception {
        registerAndGetBody("jean@example.com");

        String wrongPassword = mvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("jean@example.com", "mauvaismdp123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andReturn().getResponse().getContentAsString();

        String unknownEmail = mvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("inconnu@example.com", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(wrongPassword).isEqualTo(unknownEmail);
    }

    @Test
    void me_requiresValidToken() throws Exception {
        String body = registerAndGetBody("jean@example.com");
        String accessToken = JsonPath.read(body, "$.accessToken");

        mvc.perform(get(ME))
                .andExpect(status().isUnauthorized());

        mvc.perform(get(ME).header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jean@example.com"));

        mvc.perform(get(ME).header("Authorization", "Bearer " + accessToken + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_rotatesTokenAndDetectsReuse() throws Exception {
        String body = registerAndGetBody("jean@example.com");
        String refresh1 = JsonPath.read(body, "$.refreshToken");

        String body2 = mvc.perform(post(REFRESH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refresh1)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String refresh2 = JsonPath.read(body2, "$.refreshToken");
        assertThat(refresh2).isNotEqualTo(refresh1);

        // rejouer l'ancien token est refuse
        mvc.perform(post(REFRESH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refresh1)))
                .andExpect(status().isUnauthorized());

        // et le nouveau est revoque aussi, car la reutilisation est traitee comme un vol
        mvc.perform(post(REFRESH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refresh2)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_revokesRefreshToken() throws Exception {
        String body = registerAndGetBody("jean@example.com");
        String accessToken = JsonPath.read(body, "$.accessToken");
        String refreshToken = JsonPath.read(body, "$.refreshToken");

        mvc.perform(post(LOGOUT)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isNoContent());

        mvc.perform(post(REFRESH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_withoutAccessToken_returns401() throws Exception {
        mvc.perform(post(LOGOUT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody("peu-importe")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void health_isPublicAndHidesDetails() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    private String registerAndGetBody(String email) throws Exception {
        return mvc.perform(post(REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(email, PASSWORD, "PATIENT")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private static String registerBody(String email, String password, String role) {
        return """
                {"email":"%s","password":"%s","displayName":"Test","role":"%s"}
                """.formatted(email, password, role);
    }

    private static String loginBody(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private static String refreshBody(String refreshToken) {
        return """
                {"refreshToken":"%s"}
                """.formatted(refreshToken);
    }
}