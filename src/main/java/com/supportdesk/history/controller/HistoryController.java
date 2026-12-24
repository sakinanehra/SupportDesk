package com.supportdesk.history.controller;

import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.history.dto.HistoryResponse;
import com.supportdesk.ticket.service.TicketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/history")
public class HistoryController {

    private final TicketService ticketService;

    public HistoryController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ApiResponse<List<HistoryResponse>> history(@PathVariable Long ticketId) {
        return ApiResponse.ok(ticketService.getHistory(ticketId));
    }
}
