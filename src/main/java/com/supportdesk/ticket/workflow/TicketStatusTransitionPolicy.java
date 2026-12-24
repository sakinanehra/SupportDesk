package com.supportdesk.ticket.workflow;

import com.supportdesk.common.exception.BusinessRuleException;
import com.supportdesk.common.exception.ForbiddenException;
import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.user.entity.Role;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.supportdesk.ticket.entity.TicketStatus.ASSIGNED;
import static com.supportdesk.ticket.entity.TicketStatus.CLOSED;
import static com.supportdesk.ticket.entity.TicketStatus.ESCALATED;
import static com.supportdesk.ticket.entity.TicketStatus.IN_PROGRESS;
import static com.supportdesk.ticket.entity.TicketStatus.OPEN;
import static com.supportdesk.ticket.entity.TicketStatus.PENDING_CUSTOMER;
import static com.supportdesk.ticket.entity.TicketStatus.REOPENED;
import static com.supportdesk.ticket.entity.TicketStatus.RESOLVED;
import static com.supportdesk.user.entity.Role.COMPANY_ADMIN;
import static com.supportdesk.user.entity.Role.CUSTOMER;
import static com.supportdesk.user.entity.Role.SUPPORT_AGENT;

/**
 * The ticket state machine (SRS section 5.1) in one place.
 * Two questions are answered separately:
 *   1. Is the move allowed at all?   (structure, from the SRS table)  -> 422 when not
 *   2. Is THIS ROLE allowed to make it? (approved decisions 4 and 5)  -> 403 when not
 * Assignment (OPEN -> ASSIGNED) is only possible through the assign action, never the status endpoint.
 */
@Component
public class TicketStatusTransitionPolicy {

    private static final Set<Role> STAFF = EnumSet.of(COMPANY_ADMIN, SUPPORT_AGENT);

    private final Map<TicketStatus, Map<TicketStatus, Set<Role>>> rules = new EnumMap<>(TicketStatus.class);

    public TicketStatusTransitionPolicy() {
        allow(OPEN, ASSIGNED, EnumSet.of(COMPANY_ADMIN));                 // through "assign" only
        allow(ASSIGNED, IN_PROGRESS, STAFF);
        allow(IN_PROGRESS, PENDING_CUSTOMER, STAFF);
        allow(IN_PROGRESS, RESOLVED, STAFF);
        allow(IN_PROGRESS, ESCALATED, STAFF);                             // agents may escalate
        allow(PENDING_CUSTOMER, IN_PROGRESS, STAFF);
        allow(PENDING_CUSTOMER, RESOLVED, STAFF);
        allow(ESCALATED, IN_PROGRESS, EnumSet.of(COMPANY_ADMIN));         // only admins de-escalate
        allow(RESOLVED, CLOSED, STAFF);                                   // agents and admins close
        allow(RESOLVED, REOPENED, EnumSet.of(CUSTOMER));                  // customers reopen (time window checked elsewhere)
        allow(REOPENED, IN_PROGRESS, STAFF);
    }

    private void allow(TicketStatus from, TicketStatus to, Set<Role> roles) {
        rules.computeIfAbsent(from, key -> new EnumMap<>(TicketStatus.class)).put(to, roles);
    }

    public boolean isStructurallyAllowed(TicketStatus from, TicketStatus to) {
        return rules.getOrDefault(from, Map.of()).containsKey(to);
    }

    /** Throws the right error (422 or 403) when the status endpoint may not make this move. */
    public void assertAllowed(TicketStatus from, TicketStatus to, Role role) {
        if (!isStructurallyAllowed(from, to)) {
            throw new BusinessRuleException(
                    "Invalid status transition: " + from + " to " + to + " is not allowed.", "status");
        }
        if (to == ASSIGNED) {
            throw new BusinessRuleException("Use the assign action to assign a ticket to an agent.", "status");
        }
        if (!rules.get(from).get(to).contains(role)) {
            throw new ForbiddenException("Your role is not allowed to change the status from " + from + " to " + to + ".");
        }
    }

    /** Statuses the given role may move a ticket to from the current status (used to build the UI). */
    public List<TicketStatus> manualTransitions(TicketStatus from, Role role) {
        List<TicketStatus> result = new ArrayList<>();
        rules.getOrDefault(from, Map.of()).forEach((to, roles) -> {
            if (to != ASSIGNED && roles.contains(role)) {
                result.add(to);
            }
        });
        return result;
    }
}
