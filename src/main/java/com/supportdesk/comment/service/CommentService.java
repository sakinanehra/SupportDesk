package com.supportdesk.comment.service;

import com.supportdesk.comment.dto.CommentResponse;
import com.supportdesk.comment.entity.CommentVisibility;
import com.supportdesk.comment.entity.TicketComment;
import com.supportdesk.comment.mapper.CommentMapper;
import com.supportdesk.comment.repository.TicketCommentRepository;
import com.supportdesk.ticket.entity.Ticket;
import com.supportdesk.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Stores and reads comments. It does NOT decide who may see a ticket: TicketService proves access first
 * and passes in the Ticket. What this class does enforce is the internal-note rule when reading.
 */
@Service
public class CommentService {

    private final TicketCommentRepository commentRepository;

    public CommentService(TicketCommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Transactional
    public TicketComment add(Ticket ticket, User author, String message, CommentVisibility visibility) {
        return commentRepository.save(new TicketComment(ticket, author, message, visibility));
    }

    /**
     * @param includeInternal true only for staff. Customers get a query that cannot return internal notes,
     *                        plus a final filter as a second safety net.
     */
    @Transactional(readOnly = true)
    public List<CommentResponse> list(Ticket ticket, boolean includeInternal) {
        Long ticketId = ticket.getId();
        Long companyId = ticket.getCompany().getId();

        List<TicketComment> comments = includeInternal
                ? commentRepository.findByTicketIdAndCompanyIdOrderByCreatedAtAscIdAsc(ticketId, companyId)
                : commentRepository.findByTicketIdAndCompanyIdAndVisibilityOrderByCreatedAtAscIdAsc(
                        ticketId, companyId, CommentVisibility.PUBLIC);

        return comments.stream()
                .filter(c -> includeInternal || c.getVisibility() == CommentVisibility.PUBLIC)
                .map(CommentMapper::toResponse)
                .toList();
    }
}
