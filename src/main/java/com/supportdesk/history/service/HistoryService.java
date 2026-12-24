package com.supportdesk.history.service;

import com.supportdesk.history.dto.ActivityResponse;
import com.supportdesk.history.dto.HistoryResponse;
import com.supportdesk.history.entity.HistoryEventType;
import com.supportdesk.history.entity.TicketHistory;
import com.supportdesk.history.repository.TicketHistoryRepository;
import com.supportdesk.ticket.entity.Ticket;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HistoryService {

    private final TicketHistoryRepository historyRepository;

    public HistoryService(TicketHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    /** Joins the caller's transaction, so the history row is saved or rolled back together with the change. */
    @Transactional
    public void record(Ticket ticket, User actor, HistoryEventType eventType, String oldValue, String newValue) {
        historyRepository.save(new TicketHistory(ticket, eventType, oldValue, newValue, actor));
    }

    /** The caller must already have proven that the user may see this ticket. */
    @Transactional(readOnly = true)
    public List<HistoryResponse> list(Ticket ticket) {
        return historyRepository
                .findByTicketIdAndCompanyIdOrderByChangedAtAscIdAsc(ticket.getId(), ticket.getCompany().getId())
                .stream()
                .map(h -> new HistoryResponse(h.getId(), h.getEventType(), h.getOldValue(), h.getNewValue(),
                        h.getChangedBy().getName(), h.getChangedAt()))
                .toList();
    }

    /** Newest events first, limited to what the role may see (admin: company, agent: own tickets, customer: own tickets). */
    @Transactional(readOnly = true)
    public List<ActivityResponse> recentActivity(Long companyId, Role role, Long userId, int limit) {
        Specification<TicketHistory> spec = (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
        if (role == Role.CUSTOMER) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("ticket").get("customer").get("id"), userId));
        } else if (role == Role.SUPPORT_AGENT) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("ticket").get("assignedAgent").get("id"), userId));
        }

        PageRequest page = PageRequest.of(0, Math.min(Math.max(limit, 1), 50),
                Sort.by(Sort.Order.desc("changedAt"), Sort.Order.desc("id")));
        return historyRepository.findAll(spec, page).stream()
                .map(h -> new ActivityResponse(h.getTicket().getId(), h.getTicket().getTicketNumber(),
                        h.getTicket().getSubject(), h.getEventType(), h.getOldValue(), h.getNewValue(),
                        h.getChangedBy().getName(), h.getChangedAt()))
                .toList();
    }
}
