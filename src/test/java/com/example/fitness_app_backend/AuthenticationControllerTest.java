package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.model.User;
import com.example.fitness_app_backend.repository.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationControllerTest extends IntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    UserRepo userRepo;
    @Autowired
    BCryptPasswordEncoder encoder;

    User user;
    String email;

    @BeforeEach
    void setup(){
        email = "login-" + UUID.randomUUID() + "@example.com";
        user = new User("Test", "User", email, encoder.encode("correct-password"), UserRole.USER);
        user.setEnabled(true);
        userRepo.save(user);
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
}