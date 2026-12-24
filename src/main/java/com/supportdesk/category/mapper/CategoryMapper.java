package com.supportdesk.category.mapper;

import com.supportdesk.category.dto.CategoryResponse;
import com.supportdesk.category.entity.Category;

public final class CategoryMapper {

    private CategoryMapper() {
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(),
                category.getDescription(), category.getStatus());
    }
}
