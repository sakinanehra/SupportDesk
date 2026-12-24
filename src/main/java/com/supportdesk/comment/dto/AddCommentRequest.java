package com.supportdesk.comment.dto;

import com.supportdesk.comment.entity.CommentVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/tickets/{id}/comments. visibility is optional and defaults to PUBLIC. */
public record AddCommentRequest(

        @NotBlank(message = "Message is required")
        @Size(max = 5000, message = "Message must be at most 5000 characters")
        String message,

        CommentVisibility visibility) {
}
