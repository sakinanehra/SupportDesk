package com.supportdesk.comment.mapper;

import com.supportdesk.comment.dto.CommentResponse;
import com.supportdesk.comment.entity.TicketComment;

public final class CommentMapper {

    private CommentMapper() {
    }

    public static CommentResponse toResponse(TicketComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getAuthor().getName(),
                comment.getAuthor().getRole(),
                comment.getMessage(),
                comment.getVisibility(),
                comment.getCreatedAt());
    }
}
