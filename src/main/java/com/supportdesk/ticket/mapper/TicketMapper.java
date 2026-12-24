package com.supportdesk.ticket.mapper;

import com.supportdesk.ticket.dto.TicketDetailResponse;
import com.supportdesk.ticket.dto.TicketSummaryResponse;
import com.supportdesk.ticket.entity.Ticket;
import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.user.entity.User;

import java.util.List;

/** Associations (customer, agent, category) must already be loaded: the repository methods fetch them. */
public final class TicketMapper {

    private TicketMapper() {
    }

    public static TicketSummaryResponse toSummary(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getSubject(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory().getName(),
                ticket.getCustomer().getName(),
                agentName(ticket),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    public static TicketDetailResponse toDetail(Ticket ticket, List<TicketStatus> allowedStatuses,
                                                boolean canAssign, boolean canComment, boolean canAddInternalNote) {
        User agent = ticket.getAssignedAgent();
        return new TicketDetailResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory().getId(),
                ticket.getCategory().getName(),
                ticket.getCustomer().getName(),
                ticket.getCustomer().getEmail(),
                agent == null ? null : agent.getId(),
                agentName(ticket),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getResolvedAt(),
                ticket.getClosedAt(),
                ticket.getVersion(),
                allowedStatuses,
                canAssign,
                canComment,
                canAddInternalNote);
    }

    private static String agentName(Ticket ticket) {
        return ticket.getAssignedAgent() == null ? null : ticket.getAssignedAgent().getName();
    }
}
