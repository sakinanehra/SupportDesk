package com.supportdesk.ticket.controller;

import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.common.api.PageResponse;
import com.supportdesk.ticket.dto.AssignTicketRequest;
import com.supportdesk.ticket.dto.ChangeStatusRequest;
import com.supportdesk.ticket.dto.CreateTicketRequest;
import com.supportdesk.ticket.dto.TicketDetailResponse;
import com.supportdesk.ticket.dto.TicketFilter;
import com.supportdesk.ticket.dto.TicketSummaryResponse;
import com.supportdesk.ticket.entity.TicketPriority;
import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> create(@Valid @RequestBody CreateTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Ticket created.", ticketService.create(request)));
    }

    /** Admins see all company tickets, agents their assigned ones, customers their own. Decided server-side. */
    @GetMapping
    public ApiResponse<PageResponse<TicketSummaryResponse>> list(
            @RequestParam(required = false) List<TicketStatus> statuses,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long assignedAgentId,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(name = "q", required = false) String text,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        TicketFilter filter = new TicketFilter(statuses, priority, categoryId, assignedAgentId, unassigned, text);
        return ApiResponse.ok(ticketService.list(filter, page, size, sort, "asc".equalsIgnoreCase(direction)));
    }

    @GetMapping("/{id}")
    public ApiResponse<TicketDetailResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(ticketService.get(id));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ApiResponse<TicketDetailResponse> assign(@PathVariable Long id,
                                                    @Valid @RequestBody AssignTicketRequest request) {
        return ApiResponse.ok("Ticket assigned.", ticketService.assign(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<TicketDetailResponse> changeStatus(@PathVariable Long id,
                                                          @Valid @RequestBody ChangeStatusRequest request) {
        return ApiResponse.ok("Ticket status updated.", ticketService.changeStatus(id, request));
    }
}
