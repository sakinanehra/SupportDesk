package com.supportdesk.ticket.repository;

import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.ticket.entity.Ticket;
import com.supportdesk.ticket.entity.TicketPriority;
import com.supportdesk.ticket.entity.TicketStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;

/**
 * Building blocks for the ticket list. TicketService always starts with forCompany(...) and then adds ONE
 * role scope (forCustomer / forAgent / nothing for admins) before any user-chosen filter.
 */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> forCompany(Long companyId) {
        return (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<Ticket> forCustomer(Long customerId) {
        return (root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId);
    }

    public static Specification<Ticket> forAgent(Long agentId) {
        return (root, query, cb) -> cb.equal(root.get("assignedAgent").get("id"), agentId);
    }

    public static Specification<Ticket> hasStatusIn(Collection<TicketStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    public static Specification<Ticket> hasPriority(TicketPriority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Ticket> hasCategory(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Ticket> assignedTo(Long agentId) {
        return (root, query, cb) -> cb.equal(root.get("assignedAgent").get("id"), agentId);
    }

    public static Specification<Ticket> unassigned() {
        return (root, query, cb) -> cb.isNull(root.get("assignedAgent"));
    }

    /** Free-text search over the subject and the ticket number. */
    public static Specification<Ticket> matches(String text) {
        String pattern = InputNormalizer.likePattern(text);
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("subject")), pattern, InputNormalizer.LIKE_ESCAPE),
                cb.like(cb.lower(root.get("ticketNumber")), pattern, InputNormalizer.LIKE_ESCAPE));
    }
}
