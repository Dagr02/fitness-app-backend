package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.model.RefreshToken;
import com.example.fitness_app_backend.model.Token;
import com.example.fitness_app_backend.model.User;
import com.example.fitness_app_backend.repository.RefreshTokenRepo;
import com.example.fitness_app_backend.repository.TokenRepo;
import com.example.fitness_app_backend.repository.UserRepo;
import com.example.fitness_app_backend.service.EmailSender;
import com.example.fitness_app_backend.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationControllerTest extends IntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    UserRepo userRepo;
    @Autowired
    BCryptPasswordEncoder encoder;

    @Autowired
    RefreshTokenService refreshTokenService;
    @Autowired
    RefreshTokenRepo refreshTokenRepo;
    @Autowired
    TokenRepo tokenRepo;

    @MockitoBean
    EmailSender emailSender;

    User user;
    String email;
    UUID token;

    @BeforeEach
    void setup(){
        email = "login-" + UUID.randomUUID() + "@example.com";
        user = new User("Test", "User", email, encoder.encode("correct-password"), UserRole.USER);
        user.setEnabled(true);
        userRepo.save(user);

        token = refreshTokenService.createRefreshToken(email).getId();
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        String body = """
                {
                  "email": "%s",
                  "password": "123abc1456d"
                }
                """.formatted(email);

        mockMvc.perform(post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithCorrectPasswordReturnsAToken() throws Exception{
        String body = """
                {
                  "email": "%s",
                  "password": "correct-password"
                }
                """.formatted(email);

        mockMvc.perform(post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginBeforeConfirmingEmailReturns403() throws Exception{
        user.setEnabled(false);
        userRepo.save(user);

        String body = """
                {
                  "email": "%s",
                  "password": "correct-password"
                }
                """.formatted(email);

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void registeringSendsTheTokenOnlyByEmail() throws Exception{
        String newEmail = "new-" + UUID.randomUUID() + "@example.com";
        String body = """
                {
                  "firstname": "Test",
                  "lastname": "User",
                  "email": "%s",
                  "password": "correct-password"
                }
                """.formatted(newEmail);

        mockMvc.perform(post("/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist());

        verify(emailSender).send(eq(newEmail), contains("http://phone-test:9090/registration/confirmation?token="));
    }

    @Test
    void refreshTokenStopsWorkingAfterLogout() throws Exception {
        mockMvc.perform(delete("/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("\"" + token + "\""))
                .andExpect(status().isNoContent());

        String refreshBody = """
                    {
                        "refreshToken":"%s"
                    }
                """.formatted(token);

        mockMvc.perform(post("/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void refreshingGivesANewAccessToken() throws Exception {
        String body = """
            { "refreshToken": "%s" }
            """.formatted(token);

        mockMvc.perform(post("/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void anExpiredRefreshTokenReturns401() throws Exception {
        RefreshToken expired = refreshTokenRepo.findById(token).orElseThrow();
        expired.setExpiresAt(Instant.now().minusSeconds(60));
        refreshTokenRepo.save(expired);

        String body = """
            { "refreshToken": "%s" }
            """.formatted(token);

        mockMvc.perform(post("/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    private String confirmationToken(Instant expiresAt) {
        user.setEnabled(false);
        user = userRepo.save(user);

        String value = UUID.randomUUID().toString();
        tokenRepo.save(new Token(value, Instant.now(), expiresAt, user));
        return value;
    }

    @Test
    void confirmingAnEmailEnablesTheUser() throws Exception {
        String value = confirmationToken(Instant.now().plusSeconds(600));

        mockMvc.perform(get("/registration/confirmation").param("token", value))
                .andExpect(status().isOk());

        assertThat(userRepo.findByEmail(email).orElseThrow().isEnabled()).isTrue();
    }

    @Test
    void aConfirmationLinkOnlyWorksOnce() throws Exception {
        String value = confirmationToken(Instant.now().plusSeconds(600));

        mockMvc.perform(get("/registration/confirmation").param("token", value))
                .andExpect(status().isOk());
        mockMvc.perform(get("/registration/confirmation").param("token", value))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anExpiredConfirmationLinkDoesNotEnableTheUser() throws Exception {
        String value = confirmationToken(Instant.now().minusSeconds(60));

        mockMvc.perform(get("/registration/confirmation").param("token", value))
                .andExpect(status().isUnauthorized());

        assertThat(userRepo.findByEmail(email).orElseThrow().isEnabled()).isFalse();
    }
}