package com.knowledgehub.auth.dto;

import com.knowledgehub.users.Role;

import java.time.Instant;
import java.util.UUID;

public record RegisterResponse(
        UUID id,
        String name,
        String email,
        Role role,
        Instant createdAt
) {
}
