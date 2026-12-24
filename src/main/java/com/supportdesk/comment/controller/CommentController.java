package com.supportdesk.comment.controller;

import com.supportdesk.comment.dto.AddCommentRequest;
import com.supportdesk.comment.dto.CommentResponse;
import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Comments are a sub-resource of a ticket, so access checks (company, role scope, internal-note rules)
 * go through TicketService, which already knows who may see which ticket.
 */
@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
public class CommentController {

    private final TicketService ticketService;

    public CommentController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ApiResponse<List<CommentResponse>> list(@PathVariable Long ticketId) {
        return ApiResponse.ok(ticketService.listComments(ticketId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> add(@PathVariable Long ticketId,
                                                            @Valid @RequestBody AddCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Comment added.", ticketService.addComment(ticketId, request)));
    }
}
