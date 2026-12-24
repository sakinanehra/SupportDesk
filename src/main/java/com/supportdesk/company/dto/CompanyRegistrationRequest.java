package com.supportdesk.company.dto;

import com.supportdesk.common.validation.PasswordRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/companies. Creates the company AND its first Company Admin. */
public record CompanyRegistrationRequest(

        @NotBlank(message = "Company name is required")
        @Size(max = 150, message = "Company name must be at most 150 characters")
        String companyName,

        @NotBlank(message = "Workspace URL name is required")
        @Size(min = 3, max = 60, message = "Workspace URL name must be 3 to 60 characters")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
                message = "Use only lowercase letters, numbers and single hyphens (for example acme-support)")
        String slug,

        @NotBlank(message = "Company email is required")
        @Email(message = "Company email must be a valid email address")
        @Size(max = 255, message = "Company email must be at most 255 characters")
        String companyEmail,

        @NotBlank(message = "Admin name is required")
        @Size(max = 100, message = "Admin name must be at most 100 characters")
        String adminName,

        @NotBlank(message = "Admin email is required")
        @Email(message = "Admin email must be a valid email address")
        @Size(max = 255, message = "Admin email must be at most 255 characters")
        String adminEmail,

        @NotNull(message = "Password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
        String adminPassword) {
}
