package com.supportdesk.company.mapper;

import com.supportdesk.company.dto.CompanyResponse;
import com.supportdesk.company.dto.PublicCompanyResponse;
import com.supportdesk.company.entity.Company;

public final class CompanyMapper {

    private CompanyMapper() {
    }

    public static CompanyResponse toResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getSlug(),
                company.getEmail(), company.getStatus(), company.getCreatedAt());
    }

    public static PublicCompanyResponse toPublicResponse(Company company) {
        return new PublicCompanyResponse(company.getName(), company.getSlug());
    }
}
