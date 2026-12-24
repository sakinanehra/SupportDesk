package com.supportdesk.category.service;

import com.supportdesk.category.dto.CategoryRequest;
import com.supportdesk.category.dto.CategoryResponse;
import com.supportdesk.category.dto.UpdateCategoryRequest;
import com.supportdesk.category.entity.Category;
import com.supportdesk.category.mapper.CategoryMapper;
import com.supportdesk.category.repository.CategoryRepository;
import com.supportdesk.common.exception.ConflictException;
import com.supportdesk.common.exception.ResourceNotFoundException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.service.CompanyService;
import com.supportdesk.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryAdminService {

    private static final String DUPLICATE = "A category with this name already exists.";

    private final CategoryRepository categoryRepository;
    private final CompanyService companyService;
    private final CurrentUser currentUser;

    public CategoryAdminService(CategoryRepository categoryRepository,
                                CompanyService companyService,
                                CurrentUser currentUser) {
        this.categoryRepository = categoryRepository;
        this.companyService = companyService;
        this.currentUser = currentUser;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Long companyId = currentUser.companyId();
        String name = InputNormalizer.text(request.name());
        if (categoryRepository.existsByCompanyIdAndName(companyId, name)) {
            throw new ConflictException(DUPLICATE, "name");
        }
        Category category = new Category(companyService.getEntity(companyId), name,
                InputNormalizer.textOrNull(request.description()));
        return CategoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long categoryId, UpdateCategoryRequest request) {
        Long companyId = currentUser.companyId();
        Category category = categoryRepository.findByIdAndCompanyId(categoryId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        String name = InputNormalizer.text(request.name());
        if (categoryRepository.existsByCompanyIdAndNameAndIdNot(companyId, name, categoryId)) {
            throw new ConflictException(DUPLICATE, "name");
        }
        category.setName(name);
        category.setDescription(InputNormalizer.textOrNull(request.description()));
        category.setStatus(request.status());
        return CategoryMapper.toResponse(category);
    }
}
