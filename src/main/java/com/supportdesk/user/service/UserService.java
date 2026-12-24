package com.supportdesk.user.service;

import com.supportdesk.common.exception.BusinessRuleException;
import com.supportdesk.common.exception.ConflictException;
import com.supportdesk.common.exception.ResourceNotFoundException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.entity.Company;
import com.supportdesk.user.dto.AccountState;
import com.supportdesk.user.dto.UserResponse;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.mapper.UserMapper;
import com.supportdesk.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/** Building blocks for users. Admin use cases (list, create staff, update) live in UserAdminService. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates a user inside the given company. The raw password is hashed here and never stored.
     * For admin-created staff pass mustChangePassword = true: the password is then temporary.
     */
    @Transactional
    public User createUser(Company company, String name, String email, String rawPassword,
                           Role role, boolean mustChangePassword) {
        String normalizedEmail = InputNormalizer.email(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.", "email");
        }

        User user = new User(company, InputNormalizer.text(name), normalizedEmail,
                passwordEncoder.encode(rawPassword), role);
        user.setMustChangePassword(mustChangePassword);
        if (!mustChangePassword) {
            user.setPasswordChangedAt(Instant.now());
        }
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(InputNormalizer.email(email));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmailWithCompany(String email) {
        return userRepository.findByEmail(InputNormalizer.email(email));
    }

    /** Tenant-scoped: a user of another company is reported as "not found". */
    @Transactional(readOnly = true)
    public User requireUser(Long companyId, Long userId) {
        return userRepository.findByIdAndCompanyId(userId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    /** For ticket assignment: the user must be an ACTIVE support agent of the same company. */
    @Transactional(readOnly = true)
    public User requireActiveAgent(Long companyId, Long agentId) {
        return userRepository.findByIdAndCompanyId(agentId, companyId)
                .filter(u -> u.getRole() == Role.SUPPORT_AGENT && u.isActive())
                .orElseThrow(() -> new BusinessRuleException("The selected agent is not available.", "agentId"));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserResponse(Long userId) {
        User user = userRepository.findWithCompanyById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return UserMapper.toResponse(user);
    }

    /** One small query per API request; lets us react immediately to deactivation or suspension. */
    @Transactional(readOnly = true)
    public Optional<AccountState> findAccountState(Long userId) {
        return userRepository.findWithCompanyById(userId)
                .map(u -> new AccountState(u.isActive(), u.getCompany().isActive(), u.isMustChangePassword()));
    }

    @Transactional
    public void recordLogin(Long userId) {
        userRepository.findById(userId).ifPresent(u -> u.setLastLoginAt(Instant.now()));
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("Current password is incorrect.", "currentPassword");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("New password must be different from your current password.",
                    "newPassword");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setPasswordChangedAt(Instant.now());
    }

    /** Replaces the password with a hashed TEMPORARY one and forces a change at the next sign-in. */
    @Transactional
    public void applyTemporaryPassword(User user, String rawTemporaryPassword) {
        user.setPasswordHash(passwordEncoder.encode(rawTemporaryPassword));
        user.setMustChangePassword(true);
        user.setPasswordChangedAt(null);
    }
}
