package com.supportdesk.user.mapper;

import com.supportdesk.user.dto.UserResponse;
import com.supportdesk.user.dto.UserSummaryResponse;
import com.supportdesk.user.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    /** The user's company must already be loaded (the repository methods fetch it). */
    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.getLastLoginAt(),
                user.getCompany().getName(),
                user.getCompany().getSlug());
    }

    /** Does not touch the company, so it is safe for lists. */
    public static UserSummaryResponse toSummary(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.getLastLoginAt(),
                user.getCreatedAt());
    }
}
