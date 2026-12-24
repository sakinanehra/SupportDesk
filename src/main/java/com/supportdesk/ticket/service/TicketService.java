package com.supportdesk.ticket.service;

import com.supportdesk.category.entity.Category;
import com.supportdesk.category.service.CategoryService;
import com.supportdesk.comment.dto.AddCommentRequest;
import com.supportdesk.comment.dto.CommentResponse;
import com.supportdesk.comment.entity.CommentVisibility;
import com.supportdesk.comment.entity.TicketComment;
import com.supportdesk.comment.mapper.CommentMapper;
import com.supportdesk.comment.service.CommentService;
import com.supportdesk.common.api.PageResponse;
import com.supportdesk.common.exception.BusinessRuleException;
import com.supportdesk.common.exception.ConflictException;
import com.supportdesk.common.exception.ForbiddenException;
import com.supportdesk.common.exception.ResourceNotFoundException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.entity.Company;
import com.supportdesk.company.service.CompanyService;
import com.supportdesk.history.dto.HistoryResponse;
import com.supportdesk.history.entity.HistoryEventType;
import com.supportdesk.history.service.HistoryService;
import com.supportdesk.security.CurrentUser;
import com.supportdesk.security.CustomUserDetails;
import com.supportdesk.ticket.dto.AssignTicketRequest;
import com.supportdesk.ticket.dto.ChangeStatusRequest;
import com.supportdesk.ticket.dto.CreateTicketRequest;
import com.supportdesk.ticket.dto.TicketDetailResponse;
import com.supportdesk.ticket.dto.TicketFilter;
import com.supportdesk.ticket.dto.TicketSummaryResponse;
import com.supportdesk.ticket.entity.Ticket;
import com.supportdesk.ticket.entity.TicketStatus;
import com.supportdesk.ticket.mapper.TicketMapper;
import com.supportdesk.ticket.repository.StatusCount;
import com.supportdesk.ticket.repository.TicketRepository;
import com.supportdesk.ticket.repository.TicketSpecifications;
import com.supportdesk.ticket.workflow.TicketStatusTransitionPolicy;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * All ticket rules live here. Three habits keep tenants apart:
 *  1. the company id always comes from CurrentUser (the session), never from a request;
 *  2. every lookup is "by id AND company id", and a ticket the user may not see is reported as 404;
 *  3. every public method that changes data is one transaction (ticket + history + comment together).
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CompanyService companyService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final HistoryService historyService;
    private final CommentService commentService;
    private final CurrentUser currentUser;
    private final TicketStatusTransitionPolicy policy;
    private final int reopenWindowDays;

    public TicketService(TicketRepository ticketRepository,
                         CompanyService companyService,
                         CategoryService categoryService,
                         UserService userService,
                         HistoryService historyService,
                         CommentService commentService,
                         CurrentUser currentUser,
                         TicketStatusTransitionPolicy policy,
                         @Value("${supportdesk.tickets.reopen-window-days:7}") int reopenWindowDays) {
        this.ticketRepository = ticketRepository;
        this.companyService = companyService;
        this.categoryService = categoryService;
        this.userService = userService;
        this.historyService = historyService;
        this.commentService = commentService;
        this.currentUser = currentUser;
        this.policy = policy;
        this.reopenWindowDays = reopenWindowDays;
    }

    // ------------------------------------------------------------------ create

    @Transactional
    public TicketDetailResponse create(CreateTicketRequest request) {
        CustomUserDetails me = currentUser.get();
        if (me.getRole() != Role.CUSTOMER) {
            throw new ForbiddenException("Only customers can create tickets.");
        }
        Long companyId = me.getCompanyId();

        User customer = userService.requireUser(companyId, me.getUserId());
        Category category = categoryService.getActiveCategory(companyId, request.categoryId());
        String ticketNumber = companyService.nextTicketNumber(companyId); // locks the company row until commit
        Company company = companyService.getEntity(companyId);

        Ticket ticket = new Ticket(company, ticketNumber, customer, category,
                InputNormalizer.text(request.subject()), InputNormalizer.text(request.description()),
                request.priority());
        ticketRepository.saveAndFlush(ticket);

        historyService.record(ticket, customer, HistoryEventType.CREATED, null, TicketStatus.OPEN.name());
        return toDetail(ticket, me);
    }

    // ------------------------------------------------------------------ read

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> list(TicketFilter filter, int page, int size,
                                                    String sortField, boolean ascending) {
        CustomUserDetails me = currentUser.get();

        // 1) mandatory company scope, 2) mandatory role scope, 3) optional user filters
        Specification<Ticket> spec = TicketSpecifications.forCompany(me.getCompanyId());
        if (me.getRole() == Role.CUSTOMER) {
            spec = spec.and(TicketSpecifications.forCustomer(me.getUserId()));
        } else if (me.getRole() == Role.SUPPORT_AGENT) {
            spec = spec.and(TicketSpecifications.forAgent(me.getUserId()));
        }

        if (filter.statuses() != null && !filter.statuses().isEmpty()) {
            spec = spec.and(TicketSpecifications.hasStatusIn(filter.statuses()));
        }
        if (filter.priority() != null) {
            spec = spec.and(TicketSpecifications.hasPriority(filter.priority()));
        }
        if (filter.categoryId() != null) {
            spec = spec.and(TicketSpecifications.hasCategory(filter.categoryId()));
        }
        if (filter.unassigned()) {
            spec = spec.and(TicketSpecifications.unassigned());
        } else if (filter.assignedAgentId() != null) {
            spec = spec.and(TicketSpecifications.assignedTo(filter.assignedAgentId()));
        }
        if (InputNormalizer.textOrNull(filter.text()) != null) {
            spec = spec.and(TicketSpecifications.matches(filter.text()));
        }

        String field = "updatedAt".equals(sortField) ? "updatedAt" : "createdAt"; // whitelist
        Sort sort = Sort.by(ascending ? Sort.Order.asc(field) : Sort.Order.desc(field), Sort.Order.desc("id"));
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sort);

        return PageResponse.from(ticketRepository.findAll(spec, pageable).map(TicketMapper::toSummary));
    }

    @Transactional(readOnly = true)
    public TicketDetailResponse get(Long ticketId) {
        return toDetail(requireAccessible(ticketId), currentUser.get());
    }

    @Transactional(readOnly = true)
    public List<HistoryResponse> getHistory(Long ticketId) {
        return historyService.list(requireAccessible(ticketId));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long ticketId) {
        Ticket ticket = requireAccessible(ticketId);
        boolean staff = currentUser.role() != Role.CUSTOMER;
        return commentService.list(ticket, staff);
    }

    // ------------------------------------------------------------------ assign

    @Transactional
    public TicketDetailResponse assign(Long ticketId, AssignTicketRequest request) {
        CustomUserDetails me = currentUser.get();
        if (me.getRole() != Role.COMPANY_ADMIN) {
            throw new ForbiddenException("Only company admins can assign tickets.");
        }
        Ticket ticket = requireAccessible(ticketId);
        checkVersion(ticket, request.version());

        if (ticket.getStatus() == TicketStatus.RESOLVED || ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("Resolved or closed tickets cannot be assigned.");
        }
        User agent = userService.requireActiveAgent(me.getCompanyId(), request.agentId());
        User previous = ticket.getAssignedAgent();
        if (previous != null && previous.getId().equals(agent.getId())) {
            throw new BusinessRuleException("This ticket is already assigned to that agent.", "agentId");
        }

        User actor = userService.requireUser(me.getCompanyId(), me.getUserId());
        ticket.setAssignedAgent(agent);
        historyService.record(ticket, actor,
                previous == null ? HistoryEventType.ASSIGNED : HistoryEventType.REASSIGNED,
                previous == null ? null : previous.getName(), agent.getName());

        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.ASSIGNED);
            historyService.record(ticket, actor, HistoryEventType.STATUS_CHANGED,
                    TicketStatus.OPEN.name(), TicketStatus.ASSIGNED.name());
        }
        ticketRepository.saveAndFlush(ticket);
        return toDetail(ticket, me);
    }

    // ------------------------------------------------------------------ status

    @Transactional
    public TicketDetailResponse changeStatus(Long ticketId, ChangeStatusRequest request) {
        CustomUserDetails me = currentUser.get();
        Ticket ticket = requireAccessible(ticketId);
        checkVersion(ticket, request.version());

        TicketStatus from = ticket.getStatus();
        TicketStatus to = request.status();
        policy.assertAllowed(from, to, me.getRole());

        String note = InputNormalizer.textOrNull(request.note());
        if (to == TicketStatus.RESOLVED && note == null) {
            throw new BusinessRuleException("Please add resolution details before resolving the ticket.", "note");
        }
        if (to == TicketStatus.REOPENED) {
            if (note == null) {
                throw new BusinessRuleException("Please tell us why you are reopening this ticket.", "note");
            }
            if (!withinReopenWindow(ticket)) {
                throw new BusinessRuleException("The reopening period has expired for this ticket.");
            }
        }

        User actor = userService.requireUser(me.getCompanyId(), me.getUserId());
        applyStatus(ticket, to);
        historyService.record(ticket, actor, HistoryEventType.STATUS_CHANGED, from.name(), to.name());
        if (note != null) {
            // escalation notes stay inside the team; everything else is part of the customer conversation
            commentService.add(ticket, actor, note,
                    to == TicketStatus.ESCALATED ? CommentVisibility.INTERNAL : CommentVisibility.PUBLIC);
        }
        ticketRepository.saveAndFlush(ticket);
        return toDetail(ticket, me);
    }

    // ------------------------------------------------------------------ comments

    @Transactional
    public CommentResponse addComment(Long ticketId, AddCommentRequest request) {
        CustomUserDetails me = currentUser.get();
        Ticket ticket = requireAccessible(ticketId);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("This ticket is closed, so comments can no longer be added.");
        }

        CommentVisibility visibility = request.visibility() == null ? CommentVisibility.PUBLIC : request.visibility();
        if (me.getRole() == Role.CUSTOMER && visibility == CommentVisibility.INTERNAL) {
            throw new ForbiddenException("Customers cannot add internal notes.");
        }

        User author = userService.requireUser(me.getCompanyId(), me.getUserId());
        TicketComment comment = commentService.add(ticket, author, InputNormalizer.text(request.message()), visibility);

        // When the customer answers a question, the ticket goes back to the agent automatically.
        if (me.getRole() == Role.CUSTOMER && ticket.getStatus() == TicketStatus.PENDING_CUSTOMER) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            historyService.record(ticket, author, HistoryEventType.STATUS_CHANGED,
                    TicketStatus.PENDING_CUSTOMER.name(), TicketStatus.IN_PROGRESS.name());
            ticketRepository.saveAndFlush(ticket);
        }
        return CommentMapper.toResponse(comment);
    }

    // ------------------------------------------------------------------ dashboard support

    /** Ticket counts per status, limited to what the caller may see. Every status is present (0 if none). */
    @Transactional(readOnly = true)
    public Map<TicketStatus, Long> statusCounts() {
        CustomUserDetails me = currentUser.get();
        List<StatusCount> rows = switch (me.getRole()) {
            case COMPANY_ADMIN -> ticketRepository.countByStatusForCompany(me.getCompanyId());
            case SUPPORT_AGENT -> ticketRepository.countByStatusForAgent(me.getCompanyId(), me.getUserId());
            case CUSTOMER -> ticketRepository.countByStatusForCustomer(me.getCompanyId(), me.getUserId());
        };

        Map<TicketStatus, Long> counts = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            counts.put(status, 0L);
        }
        for (StatusCount row : rows) {
            counts.put(row.getStatus(), row.getTotal());
        }
        return counts;
    }

    // ------------------------------------------------------------------ helpers

    /** Finds the ticket in the caller's company AND checks the role scope. Anything else is a 404. */
    private Ticket requireAccessible(Long ticketId) {
        CustomUserDetails me = currentUser.get();
        Ticket ticket = ticketRepository.findByIdAndCompanyId(ticketId, me.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));

        boolean allowed = switch (me.getRole()) {
            case COMPANY_ADMIN -> true;
            case SUPPORT_AGENT -> ticket.getAssignedAgent() != null
                    && ticket.getAssignedAgent().getId().equals(me.getUserId());
            case CUSTOMER -> ticket.getCustomer().getId().equals(me.getUserId());
        };
        if (!allowed) {
            throw new ResourceNotFoundException("Ticket not found.");
        }
        return ticket;
    }

    /** Optimistic locking, step 1: reject a request that was built from an out-of-date screen. */
    private void checkVersion(Ticket ticket, Long expectedVersion) {
        if (!ticket.getVersion().equals(expectedVersion)) {
            throw new ConflictException("This ticket was modified by someone else. Please refresh and try again.");
        }
    }

    private void applyStatus(Ticket ticket, TicketStatus to) {
        Instant now = Instant.now();
        ticket.setStatus(to);
        switch (to) {
            case RESOLVED -> {
                ticket.setResolvedAt(now);
                ticket.setClosedAt(null);
            }
            case CLOSED -> ticket.setClosedAt(now);
            case REOPENED -> {
                ticket.setResolvedAt(null);
                ticket.setClosedAt(null);
            }
            default -> {
                // no timestamps change for the other statuses
            }
        }
    }

    private boolean withinReopenWindow(Ticket ticket) {
        return ticket.getResolvedAt() != null
                && ticket.getResolvedAt().isAfter(Instant.now().minus(reopenWindowDays, ChronoUnit.DAYS));
    }

    private TicketDetailResponse toDetail(Ticket ticket, CustomUserDetails me) {
        List<TicketStatus> allowed = policy.manualTransitions(ticket.getStatus(), me.getRole()).stream()
                .filter(s -> s != TicketStatus.REOPENED || withinReopenWindow(ticket))
                .toList();
        boolean open = ticket.getStatus() != TicketStatus.CLOSED;
        boolean canAssign = me.getRole() == Role.COMPANY_ADMIN
                && ticket.getStatus() != TicketStatus.RESOLVED && open;
        boolean canInternal = me.getRole() != Role.CUSTOMER && open;
        return TicketMapper.toDetail(ticket, allowed, canAssign, open, canInternal);
    }
}
