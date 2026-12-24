package com.supportdesk.user.repository;

import com.supportdesk.user.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    // The email column uses a case-insensitive collation, so lookups ignore case.
    // The entity graph loads the company in the same query (no lazy-loading surprises later).
    @EntityGraph(attributePaths = "company")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "company")
    Optional<User> findWithCompanyById(Long id);

    /** Tenant-scoped lookup: a user of another company is simply "not found". */
    Optional<User> findByIdAndCompanyId(Long id, Long companyId);

    boolean existsByEmail(String email);
}
