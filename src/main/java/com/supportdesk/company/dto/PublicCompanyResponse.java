package com.supportdesk.company.dto;

/** The only company details exposed to anonymous visitors (used by the customer registration page). */
public record PublicCompanyResponse(String name, String slug) {
}
