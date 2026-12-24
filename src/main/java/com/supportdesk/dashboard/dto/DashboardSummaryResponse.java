package com.supportdesk.dashboard.dto;

import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.user.entity.Role;

import java.util.Map;

/** All numbers come from real database counts, limited to what the caller may see. */
public record DashboardSummaryResponse(
        Role role,
        long total,
        long open,
        long inProgress,
        long pending,
        long resolved,
        Map<TicketStatus, Long> byStatus) {
}
