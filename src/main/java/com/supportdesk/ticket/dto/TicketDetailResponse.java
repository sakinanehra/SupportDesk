package com.supportdesk.ticket.dto;

import com.supportdesk.ticket.entity.TicketPriority;
import com.supportdesk.ticket.entity.TicketStatus;

import java.time.Instant;
import java.util.List;

/**
 * Full ticket for the detail page. The last four fields tell the UI what THIS user may do,
 * but the server re-checks every action anyway.
 */
public record TicketDetailResponse(
        Long id,
        String ticketNumber,
        String subject,
        String description,
        TicketStatus status,
        TicketPriority priority,
        Long categoryId,
        String categoryName,
        String customerName,
        String customerEmail,
        Long assignedAgentId,
        String assignedAgentName,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        Instant closedAt,
        Long version,
        List<TicketStatus> allowedStatuses,
        boolean canAssign,
        boolean canComment,
        boolean canAddInternalNote) {
}
