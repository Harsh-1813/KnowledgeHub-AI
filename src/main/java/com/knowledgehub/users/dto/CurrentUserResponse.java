package com.knowledgehub.users.dto;

import com.knowledgehub.users.Role;

import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String name,
        String email,
        Role role
) {}
