package com.supportdesk.comment.dto;

import com.supportdesk.comment.entity.CommentVisibility;
import com.supportdesk.user.entity.Role;

import java.time.Instant;

public record CommentResponse(
        Long id,
        String authorName,
        Role authorRole,
        String message,
        CommentVisibility visibility,
        Instant createdAt) {
}
