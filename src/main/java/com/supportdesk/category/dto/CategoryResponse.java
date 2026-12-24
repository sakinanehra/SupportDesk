package com.supportdesk.category.dto;

import com.supportdesk.category.entity.CategoryStatus;

public record CategoryResponse(Long id, String name, String description, CategoryStatus status) {
}
