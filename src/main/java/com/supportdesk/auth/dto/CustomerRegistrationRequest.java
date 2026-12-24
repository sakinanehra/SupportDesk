package com.supportdesk.auth.dto;

import com.supportdesk.common.validation.PasswordRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/register. The company is identified by its public slug, never by a numeric ID. */
public record CustomerRegistrationRequest(

        @NotBlank(message = "Company is required")
        @Size(max = 60, message = "Company is invalid")
        String companySlug,

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @NotNull(message = "Password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
        String password) {
}
