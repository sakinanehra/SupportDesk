package com.supportdesk.category.controller;

import com.supportdesk.category.dto.CategoryRequest;
import com.supportdesk.category.dto.CategoryResponse;
import com.supportdesk.category.dto.UpdateCategoryRequest;
import com.supportdesk.category.service.CategoryAdminService;
import com.supportdesk.category.service.CategoryService;
import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.security.CurrentUser;
import com.supportdesk.user.entity.Role;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryAdminService categoryAdminService;
    private final CurrentUser currentUser;

    public CategoryController(CategoryService categoryService,
                              CategoryAdminService categoryAdminService,
                              CurrentUser currentUser) {
        this.categoryService = categoryService;
        this.categoryAdminService = categoryAdminService;
        this.currentUser = currentUser;
    }

    /** Everyone sees active categories; only admins may ask for inactive ones too. */
    @GetMapping
    public ApiResponse<List<CategoryResponse>> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        boolean admin = currentUser.role() == Role.COMPANY_ADMIN;
        return ApiResponse.ok(categoryService.list(currentUser.companyId(), includeInactive && admin));
    }

    @PostMapping
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Category created.", categoryAdminService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ApiResponse<CategoryResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody UpdateCategoryRequest request) {
        return ApiResponse.ok("Category updated.", categoryAdminService.update(id, request));
    }
}
