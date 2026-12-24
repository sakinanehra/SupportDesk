package com.supportdesk.company.dto;

import com.supportdesk.company.entity.CompanyStatus;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String name,
        String slug,
        String email,
        CompanyStatus status,
        Instant createdAt) {
}
