package com.supportdesk.company.dto;

import com.supportdesk.user.dto.UserResponse;

public record CompanyRegistrationResponse(CompanyResponse company, UserResponse admin) {
}
