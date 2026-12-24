package com.supportdesk.user.dto;

/** The temporary password is returned exactly once, here. Only its BCrypt hash is stored. */
public record CreatedUserResponse(UserSummaryResponse user, String temporaryPassword) {
}
