package com.knowledgehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JwtConfigurationTest {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Test
    void jwtSecretShouldBeLoaded() {
        assertNotNull(jwtSecret);
        assertFalse(jwtSecret.isBlank());
        assertEquals(44, jwtSecret.length());

        System.out.println("JWT secret successfully loaded from configuration.");
    }
}