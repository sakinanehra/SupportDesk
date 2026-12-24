package com.supportdesk.history.dto;

import com.supportdesk.history.entity.HistoryEventType;

import java.time.Instant;

/** One line of the dashboard's "recent activity" list. */
public record ActivityResponse(
        Long ticketId,
        String ticketNumber,
        String ticketSubject,
        HistoryEventType eventType,
        String oldValue,
        String newValue,
        String changedByName,
        Instant changedAt) {
}
