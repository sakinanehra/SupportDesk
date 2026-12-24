package com.supportdesk.comment.repository;

import com.supportdesk.comment.entity.CommentVisibility;
import com.supportdesk.comment.entity.TicketComment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {

    /** Staff view: public replies and internal notes, oldest first. */
    @EntityGraph(attributePaths = "author")
    List<TicketComment> findByTicketIdAndCompanyIdOrderByCreatedAtAscIdAsc(Long ticketId, Long companyId);

    /** Customer view: the visibility filter is part of the query, so internal notes are never even loaded. */
    @EntityGraph(attributePaths = "author")
    List<TicketComment> findByTicketIdAndCompanyIdAndVisibilityOrderByCreatedAtAscIdAsc(
            Long ticketId, Long companyId, CommentVisibility visibility);
}
