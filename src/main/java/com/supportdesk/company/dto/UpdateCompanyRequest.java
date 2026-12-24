package com.supportdesk.company.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/companies/me (admin only). The workspace slug cannot be changed. */
public record UpdateCompanyRequest(

        @NotBlank(message = "Company name is required")
        @Size(max = 150, message = "Company name must be at most 150 characters")
        String name,

        @NotBlank(message = "Company email is required")
        @Email(message = "Company email must be a valid email address")
        @Size(max = 255, message = "Company email must be at most 255 characters")
        String email) {
}
