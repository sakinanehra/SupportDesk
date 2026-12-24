package com.supportdesk.category.dto;

import com.supportdesk.category.entity.CategoryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/categories/{id}. Categories are deactivated (never deleted) so old tickets keep their category. */
public record UpdateCategoryRequest(

        @NotBlank(message = "Category name is required")
        @Size(max = 80, message = "Category name must be at most 80 characters")
        String name,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description,

        @NotNull(message = "Status is required")
        CategoryStatus status) {
}
