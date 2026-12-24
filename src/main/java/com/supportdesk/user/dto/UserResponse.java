package com.supportdesk.user.dto;

import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.UserStatus;

import java.time.Instant;

/** What the API reveals about a user. Never includes the password hash. */
public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        UserStatus status,
        boolean mustChangePassword,
        Instant lastLoginAt,
        String companyName,
        String companySlug) {
}
