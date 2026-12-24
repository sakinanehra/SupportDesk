package com.supportdesk.history.repository;

import com.supportdesk.history.entity.TicketHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TicketHistoryRepository
        extends JpaRepository<TicketHistory, Long>, JpaSpecificationExecutor<TicketHistory> {

    @EntityGraph(attributePaths = "changedBy")
    List<TicketHistory> findByTicketIdAndCompanyIdOrderByChangedAtAscIdAsc(Long ticketId, Long companyId);

    @Override
    @EntityGraph(attributePaths = {"ticket", "changedBy"})
    Page<TicketHistory> findAll(Specification<TicketHistory> spec, Pageable pageable);
}
