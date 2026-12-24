package com.supportdesk.company.controller;

import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.company.dto.CompanyRegistrationRequest;
import com.supportdesk.company.dto.CompanyRegistrationResponse;
import com.supportdesk.company.dto.CompanyResponse;
import com.supportdesk.company.dto.PublicCompanyResponse;
import com.supportdesk.company.dto.UpdateCompanyRequest;
import com.supportdesk.company.service.CompanyService;
import com.supportdesk.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;
    private final CurrentUser currentUser;

    public CompanyController(CompanyService companyService, CurrentUser currentUser) {
        this.companyService = companyService;
        this.currentUser = currentUser;
    }

    /** Public: register a new company workspace together with its first admin. */
    @PostMapping
    public ResponseEntity<ApiResponse<CompanyRegistrationResponse>> register(
            @Valid @RequestBody CompanyRegistrationRequest request) {
        CompanyRegistrationResponse created = companyService.registerCompany(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Workspace created. You can now sign in.", created));
    }

    /** Public: lets the customer registration page show the company name for a slug. */
    @GetMapping("/public/{slug}")
    public ApiResponse<PublicCompanyResponse> publicProfile(@PathVariable String slug) {
        return ApiResponse.ok(companyService.getPublicProfile(slug));
    }

    /** The caller's own company. Note: no company ID in the URL, it comes from the session. */
    @GetMapping("/me")
    public ApiResponse<CompanyResponse> myCompany() {
        return ApiResponse.ok(companyService.getCompany(currentUser.companyId()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ApiResponse<CompanyResponse> updateMyCompany(@Valid @RequestBody UpdateCompanyRequest request) {
        return ApiResponse.ok("Company details updated.",
                companyService.updateCompany(currentUser.companyId(), request));
    }
}
