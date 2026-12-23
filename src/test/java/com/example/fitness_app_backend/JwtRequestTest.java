package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.model.User;
import com.example.fitness_app_backend.repository.UserRepo;
import com.example.fitness_app_backend.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JwtRequestTest extends IntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    UserRepo userRepo;
    @Autowired
    JwtService jwtService;

    @Test
    void aValidTokenIsAccepted() throws Exception {
        User user = userRepo.save(new User("Test", "User", "jwt-" + UUID.randomUUID() + "@example.com", "irrelevant", UserRole.USER));

        mockMvc.perform(get("/api/exercises")
                        .header("Authorization", "Bearer " + jwtService.generateToken(user)))
                .andExpect(status().isOk());
    }

    @Test
    void aRequestWithoutATokenIsRefused() throws Exception {
        mockMvc.perform(get("/api/exercises"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aFakeTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/exercises")
                        .header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }
}