package com.supportdesk.user.service;

import com.supportdesk.common.api.PageResponse;
import com.supportdesk.common.exception.BusinessRuleException;
import com.supportdesk.common.exception.ResourceNotFoundException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.entity.Company;
import com.supportdesk.company.service.CompanyService;
import com.supportdesk.security.CurrentUser;
import com.supportdesk.user.dto.CreateUserRequest;
import com.supportdesk.user.dto.CreatedUserResponse;
import com.supportdesk.user.dto.ResetPasswordResponse;
import com.supportdesk.user.dto.UpdateUserRequest;
import com.supportdesk.user.dto.UserSummaryResponse;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.entity.UserStatus;
import com.supportdesk.user.mapper.UserMapper;
import com.supportdesk.user.repository.UserRepository;
import com.supportdesk.user.repository.UserSpecifications;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Company-admin use cases for managing the team. Every query starts from the caller's company id,
 * which comes from the session (CurrentUser), never from the request.
 */
@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final CompanyService companyService;
    private final CurrentUser currentUser;
    private final TemporaryPasswordGenerator passwordGenerator;

    public UserAdminService(UserRepository userRepository,
                            UserService userService,
                            CompanyService companyService,
                            CurrentUser currentUser,
                            TemporaryPasswordGenerator passwordGenerator) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.companyService = companyService;
        this.currentUser = currentUser;
        this.passwordGenerator = passwordGenerator;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> list(Role role, UserStatus status, String text, int page, int size) {
        Specification<User> spec = UserSpecifications.forCompany(currentUser.companyId());
        if (role != null) {
            spec = spec.and(UserSpecifications.hasRole(role));
        }
        if (status != null) {
            spec = spec.and(UserSpecifications.hasStatus(status));
        }
        if (InputNormalizer.textOrNull(text) != null) {
            spec = spec.and(UserSpecifications.matches(text));
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")));
        return PageResponse.from(userRepository.findAll(spec, pageable).map(UserMapper::toSummary));
    }

    @Transactional
    public CreatedUserResponse create(CreateUserRequest request) {
        if (request.role() == Role.CUSTOMER) {
            throw new BusinessRuleException(
                    "Customers create their own accounts through your registration link.", "role");
        }
        Company company = companyService.getEntity(currentUser.companyId());
        String temporaryPassword = passwordGenerator.generate();
        User user = userService.createUser(company, request.name(), request.email(),
                temporaryPassword, request.role(), true);
        return new CreatedUserResponse(UserMapper.toSummary(user), temporaryPassword);
    }

    @Transactional
    public UserSummaryResponse update(Long userId, UpdateUserRequest request) {
        User user = findInMyCompany(userId);
        if (user.getId().equals(currentUser.id()) && request.status() == UserStatus.INACTIVE) {
            throw new BusinessRuleException("You cannot deactivate your own account.", "status");
        }
        user.setName(InputNormalizer.text(request.name()));
        user.setStatus(request.status());
        return UserMapper.toSummary(user);
    }

    @Transactional
    public ResetPasswordResponse resetPassword(Long userId) {
        User user = findInMyCompany(userId);
        if (user.getId().equals(currentUser.id())) {
            throw new BusinessRuleException("Use 'Change password' to change your own password.");
        }
        String temporaryPassword = passwordGenerator.generate();
        userService.applyTemporaryPassword(user, temporaryPassword);
        return new ResetPasswordResponse(temporaryPassword);
    }

    private User findInMyCompany(Long userId) {
        return userRepository.findByIdAndCompanyId(userId, currentUser.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
