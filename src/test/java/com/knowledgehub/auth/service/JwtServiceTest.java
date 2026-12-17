package com.knowledgehub.auth.service;

import com.knowledgehub.users.Role;
import com.knowledgehub.users.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private JwtService jwtService;
    private String testSecret; 

    @BeforeEach
    void setUp() {
        // Generate a deterministic 256-bit test key.
        // This is test-only, not your real application secret.
        byte[] keyBytes = new byte[32];
        java.util.Arrays.fill(keyBytes, (byte) 1);

        testSecret = Base64.getEncoder()
                .encodeToString(keyBytes);

        jwtService = new JwtService(testSecret, 900000);
    }

    @Test
    void shouldGenerateAndValidateToken() {

        User user = mock(User.class);

        UUID userId = UUID.randomUUID();

        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("test@example.com");
        when(user.getRole()).thenReturn(Role.USER);

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token));
        assertEquals(userId.toString(),
                jwtService.extractUserId(token));
        assertEquals("test@example.com",
                jwtService.extractEmail(token));
    }

    @Test
    void shouldRejectExpiredToken() {

        byte[] keyBytes = Base64.getDecoder()
                .decode(testSecret);

        var key = Keys.hmacShaKeyFor(keyBytes);

        Date now = new Date();

        String expiredToken = Jwts.builder()
                .subject("test-user")
                .issuedAt(new Date(now.getTime() - 120000))
                .expiration(new Date(now.getTime() - 60000))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertFalse(jwtService.isTokenValid(expiredToken));
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {

        byte[] differentKeyBytes = new byte[32];
        java.util.Arrays.fill(
                differentKeyBytes, (byte) 2
        );

        String differentSecret = Base64.getEncoder()
                .encodeToString(differentKeyBytes);

        JwtService anotherJwtService =
                new JwtService(differentSecret, 900000);

        User user = mock(User.class);

        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getEmail()).thenReturn("test@example.com");
        when(user.getRole()).thenReturn(Role.USER);

        String token = jwtService.generateToken(user);

        assertFalse(anotherJwtService.isTokenValid(token));
    }
}
