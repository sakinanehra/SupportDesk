package com.supportdesk.history.dto;

import com.supportdesk.history.entity.HistoryEventType;

import java.time.Instant;

public record HistoryResponse(
        Long id,
        HistoryEventType eventType,
        String oldValue,
        String newValue,
        String changedByName,
        Instant changedAt) {
}
