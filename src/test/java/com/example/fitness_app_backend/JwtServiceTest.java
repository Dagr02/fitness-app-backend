package com.example.fitness_app_backend;

import com.example.fitness_app_backend.enums.UserRole;
import com.example.fitness_app_backend.exceptions.auth.TokenExpiredException;
import com.example.fitness_app_backend.model.User;
import com.example.fitness_app_backend.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    JwtService jwtService = new JwtService();
    User dan = new User("Dan", "User", "dan@example.com", "irrelevant", UserRole.USER);
    User stranger = new User("Stranger", "User", "stranger@example.com", "irrelevant", UserRole.USER);

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(jwtService, "secretKey",
                "dGVzdC1vbmx5LWtleS10ZXN0LW9ubHkta2V5LXRlc3Qtb25seS1rZXk=");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);
    }

    @Test
    void acceptsAValidToken() {
        String token = jwtService.generateToken(dan);
        assertThat(jwtService.isTokenValid(token, dan)).isTrue();
    }

    @Test
    void refusesSomeoneElsesToken() {
        String dansToken = jwtService.generateToken(dan);
        assertThat(jwtService.isTokenValid(dansToken,stranger)).isFalse();
    }

    @Test
    void refusesAnExpiredToken() {
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", -1_000L);
        String token = jwtService.generateToken(dan);

        assertThatThrownBy(() -> jwtService.isTokenValid(token, dan))
                .isInstanceOf(TokenExpiredException.class);
    }
}