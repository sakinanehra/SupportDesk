package com.supportdesk.company.service;

import com.supportdesk.category.service.CategoryService;
import com.supportdesk.common.exception.ConflictException;
import com.supportdesk.common.exception.ResourceNotFoundException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.dto.CompanyRegistrationRequest;
import com.supportdesk.company.dto.CompanyRegistrationResponse;
import com.supportdesk.company.dto.CompanyResponse;
import com.supportdesk.company.dto.PublicCompanyResponse;
import com.supportdesk.company.dto.UpdateCompanyRequest;
import com.supportdesk.company.entity.Company;
import com.supportdesk.company.mapper.CompanyMapper;
import com.supportdesk.company.repository.CompanyRepository;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.mapper.UserMapper;
import com.supportdesk.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private static final String COMPANY_NOT_FOUND = "Company not found or not accepting registrations.";

    private final CompanyRepository companyRepository;
    private final UserService userService;
    private final CategoryService categoryService;

    public CompanyService(CompanyRepository companyRepository,
                          UserService userService,
                          CategoryService categoryService) {
        this.companyRepository = companyRepository;
        this.userService = userService;
        this.categoryService = categoryService;
    }

    /**
     * Creates the company, its first admin and the default categories in ONE transaction:
     * if any step fails, nothing is saved (no half-created workspaces).
     */
    @Transactional
    public CompanyRegistrationResponse registerCompany(CompanyRegistrationRequest request) {
        String slug = InputNormalizer.slug(request.slug());

        if (companyRepository.existsBySlug(slug)) {
            throw new ConflictException("This workspace URL is already taken.", "slug");
        }
        if (userService.emailExists(request.adminEmail())) {
            throw new ConflictException("An account with this email already exists.", "adminEmail");
        }

        Company company = companyRepository.save(new Company(
                InputNormalizer.text(request.companyName()),
                slug,
                InputNormalizer.email(request.companyEmail())));

        User admin = userService.createUser(company, request.adminName(), request.adminEmail(),
                request.adminPassword(), Role.COMPANY_ADMIN, false);

        categoryService.createDefaultCategories(company);

        return new CompanyRegistrationResponse(CompanyMapper.toResponse(company), UserMapper.toResponse(admin));
    }

    /** Used by the public registration page. Suspended companies look the same as unknown ones. */
    @Transactional(readOnly = true)
    public PublicCompanyResponse getPublicProfile(String slug) {
        return CompanyMapper.toPublicResponse(getActiveCompanyBySlug(slug));
    }

    /** Used by customer registration: the company must exist AND be active. */
    @Transactional(readOnly = true)
    public Company getActiveCompanyBySlug(String slug) {
        return companyRepository.findBySlug(InputNormalizer.slug(slug))
                .filter(Company::isActive)
                .orElseThrow(() -> new ResourceNotFoundException(COMPANY_NOT_FOUND));
    }

    /** The companyId comes from the authenticated session (never from the client). */
    @Transactional(readOnly = true)
    public CompanyResponse getCompany(Long companyId) {
        return CompanyMapper.toResponse(getEntity(companyId));
    }

    /** Entity access for other features that need to attach a new row to the caller's company. */
    @Transactional(readOnly = true)
    public Company getEntity(Long companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found."));
    }

    @Transactional
    public CompanyResponse updateCompany(Long companyId, UpdateCompanyRequest request) {
        Company company = getEntity(companyId);
        company.setName(InputNormalizer.text(request.name()));
        company.setEmail(InputNormalizer.email(request.email()));
        return CompanyMapper.toResponse(company);
    }

    /**
     * Returns the next ticket number such as SD-0042. The company row is locked (SELECT ... FOR UPDATE)
     * until the surrounding transaction ends, so two simultaneous requests can never get the same number.
     * Must be called inside the ticket-creation transaction.
     */
    @Transactional
    public String nextTicketNumber(Long companyId) {
        Company company = companyRepository.findByIdForUpdate(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found."));
        return String.format("SD-%04d", company.nextTicketSequence());
    }
}
