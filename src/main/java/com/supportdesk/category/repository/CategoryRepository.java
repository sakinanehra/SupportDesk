package com.supportdesk.category.repository;

import com.supportdesk.category.entity.Category;
import com.supportdesk.category.entity.CategoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByCompanyIdOrderByNameAsc(Long companyId);

    List<Category> findByCompanyIdAndStatusOrderByNameAsc(Long companyId, CategoryStatus status);

    Optional<Category> findByIdAndCompanyId(Long id, Long companyId);

    boolean existsByCompanyIdAndName(Long companyId, String name);

    boolean existsByCompanyIdAndNameAndIdNot(Long companyId, String name, Long id);
}
