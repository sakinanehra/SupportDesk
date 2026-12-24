package com.supportdesk.dashboard.service;

import com.supportdesk.dashboard.dto.DashboardSummaryResponse;
import com.supportdesk.history.dto.ActivityResponse;
import com.supportdesk.history.service.HistoryService;
import com.supportdesk.security.CurrentUser;
import com.supportdesk.security.CustomUserDetails;
import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.ticket.service.TicketService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final TicketService ticketService;
    private final HistoryService historyService;
    private final CurrentUser currentUser;

    public DashboardService(TicketService ticketService, HistoryService historyService, CurrentUser currentUser) {
        this.ticketService = ticketService;
        this.historyService = historyService;
        this.currentUser = currentUser;
    }

    public DashboardSummaryResponse summary() {
        Map<TicketStatus, Long> counts = ticketService.statusCounts();

        // card groups: Open = new work, In progress = being handled, Pending = waiting for the customer, Resolved = done
        long open = sum(counts, TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.REOPENED);
        long inProgress = sum(counts, TicketStatus.IN_PROGRESS, TicketStatus.ESCALATED);
        long pending = sum(counts, TicketStatus.PENDING_CUSTOMER);
        long resolved = sum(counts, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        long total = open + inProgress + pending + resolved;

        return new DashboardSummaryResponse(currentUser.role(), total, open, inProgress, pending, resolved, counts);
    }

    public List<ActivityResponse> recentActivity(int limit) {
        CustomUserDetails me = currentUser.get();
        return historyService.recentActivity(me.getCompanyId(), me.getRole(), me.getUserId(), limit);
    }

    private long sum(Map<TicketStatus, Long> counts, TicketStatus... statuses) {
        long total = 0;
        for (TicketStatus status : statuses) {
            total += counts.getOrDefault(status, 0L);
        }
        return total;
    }
}
