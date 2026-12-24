package com.supportdesk.user.dto;

import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.UserStatus;

import java.time.Instant;

/** One row of the team list. Deliberately has no company or password fields. */
public record UserSummaryResponse(
        Long id,
        String name,
        String email,
        Role role,
        UserStatus status,
        boolean mustChangePassword,
        Instant lastLoginAt,
        Instant createdAt) {
}
