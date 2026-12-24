package com.supportdesk.category.service;

import com.supportdesk.category.dto.CategoryResponse;
import com.supportdesk.category.entity.Category;
import com.supportdesk.category.entity.CategoryStatus;
import com.supportdesk.category.mapper.CategoryMapper;
import com.supportdesk.category.repository.CategoryRepository;
import com.supportdesk.common.exception.BusinessRuleException;
import com.supportdesk.company.entity.Company;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Building blocks for categories. Admin use cases (create, update) live in CategoryAdminService. */
@Service
public class CategoryService {

    private record DefaultCategory(String name, String description) {
    }

    // Every ticket needs a valid category (BR-007), so each new company starts with a sensible set.
    private static final List<DefaultCategory> DEFAULT_CATEGORIES = List.of(
            new DefaultCategory("Billing", "Payments, invoices and refunds"),
            new DefaultCategory("Technical Support", "Something is not working as expected"),
            new DefaultCategory("Account & Access", "Login, password and account settings"),
            new DefaultCategory("General Inquiry", "Questions about products or services"),
            new DefaultCategory("Feature Request", "Suggestions and improvement ideas"));

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** Runs inside the company-registration transaction. */
    @Transactional
    public void createDefaultCategories(Company company) {
        categoryRepository.saveAll(DEFAULT_CATEGORIES.stream()
                .map(d -> new Category(company, d.name(), d.description()))
                .toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long companyId, boolean includeInactive) {
        List<Category> categories = includeInactive
                ? categoryRepository.findByCompanyIdOrderByNameAsc(companyId)
                : categoryRepository.findByCompanyIdAndStatusOrderByNameAsc(companyId, CategoryStatus.ACTIVE);
        return categories.stream().map(CategoryMapper::toResponse).toList();
    }

    /** For ticket creation: the category must belong to the company AND be active. */
    @Transactional(readOnly = true)
    public Category getActiveCategory(Long companyId, Long categoryId) {
        return categoryRepository.findByIdAndCompanyId(categoryId, companyId)
                .filter(c -> c.getStatus() == CategoryStatus.ACTIVE)
                .orElseThrow(() -> new BusinessRuleException("Please choose a valid category.", "categoryId"));
    }
}
