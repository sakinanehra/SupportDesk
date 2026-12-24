package com.supportdesk.ticket.repository;

import com.supportdesk.ticket.entity.TicketStatus;

/** Projection for "how many tickets per status" queries. */
public interface StatusCount {

    TicketStatus getStatus();

    Long getTotal();
}
