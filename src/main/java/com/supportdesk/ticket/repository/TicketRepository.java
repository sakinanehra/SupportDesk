package com.supportdesk.ticket.repository;

import com.supportdesk.ticket.entity.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    /** Tenant-scoped lookup; the associations the screens need are loaded in the same query. */
    @EntityGraph(attributePaths = {"customer", "assignedAgent", "category"})
    Optional<Ticket> findByIdAndCompanyId(Long id, Long companyId);

    @Override
    @EntityGraph(attributePaths = {"customer", "assignedAgent", "category"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

    @Query("select t.status as status, count(t) as total from Ticket t "
            + "where t.company.id = :companyId group by t.status")
    List<StatusCount> countByStatusForCompany(@Param("companyId") Long companyId);

    @Query("select t.status as status, count(t) as total from Ticket t "
            + "where t.company.id = :companyId and t.assignedAgent.id = :agentId group by t.status")
    List<StatusCount> countByStatusForAgent(@Param("companyId") Long companyId, @Param("agentId") Long agentId);

    @Query("select t.status as status, count(t) as total from Ticket t "
            + "where t.company.id = :companyId and t.customer.id = :customerId group by t.status")
    List<StatusCount> countByStatusForCustomer(@Param("companyId") Long companyId,
                                               @Param("customerId") Long customerId);
}
