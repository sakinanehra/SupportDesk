package com.supportdesk.auth.service;

import com.supportdesk.auth.dto.ChangePasswordRequest;
import com.supportdesk.auth.dto.CustomerRegistrationRequest;
import com.supportdesk.auth.dto.LoginRequest;
import com.supportdesk.common.exception.ForbiddenException;
import com.supportdesk.common.exception.UnauthorizedException;
import com.supportdesk.common.util.InputNormalizer;
import com.supportdesk.company.entity.Company;
import com.supportdesk.company.service.CompanyService;
import com.supportdesk.security.CurrentUser;
import com.supportdesk.security.CustomUserDetails;
import com.supportdesk.security.CustomUserDetailsService;
import com.supportdesk.security.LoginAttemptService;
import com.supportdesk.security.SessionAuthenticator;
import com.supportdesk.user.dto.UserResponse;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.User;
import com.supportdesk.user.mapper.UserMapper;
import com.supportdesk.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    // One message for "unknown email" and "wrong password": attackers cannot discover which emails exist.
    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final SessionAuthenticator sessionAuthenticator;
    private final UserService userService;
    private final CompanyService companyService;
    private final CurrentUser currentUser;
    private final LoginAttemptService loginAttemptService;

    public AuthService(AuthenticationManager authenticationManager,
                       CustomUserDetailsService userDetailsService,
                       SessionAuthenticator sessionAuthenticator,
                       UserService userService,
                       CompanyService companyService,
                       CurrentUser currentUser,
                       LoginAttemptService loginAttemptService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.sessionAuthenticator = sessionAuthenticator;
        this.userService = userService;
        this.companyService = companyService;
        this.currentUser = currentUser;
        this.loginAttemptService = loginAttemptService;
    }

    /** Customer self-registration through a company's slug link. Always creates a CUSTOMER. */
    @Transactional
    public UserResponse registerCustomer(CustomerRegistrationRequest request) {
        Company company = companyService.getActiveCompanyBySlug(request.companySlug());
        User user = userService.createUser(company, request.name(), request.email(),
                request.password(), Role.CUSTOMER, false);
        return UserMapper.toResponse(user);
    }

    public UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String email = InputNormalizer.email(request.email());
        String attemptKey = email + "|" + httpRequest.getRemoteAddr();

        // Refuse immediately while locked out (even if the password would be right)
        loginAttemptService.assertNotLocked(attemptKey);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (BadCredentialsException ex) {
            loginAttemptService.recordFailure(attemptKey);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        loginAttemptService.reset(attemptKey);

        // Status checks happen only AFTER the password is proven correct, so they cannot be used to probe accounts.
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        if (!principal.isUserActive()) {
            throw new ForbiddenException("Your account has been deactivated. Please contact your company administrator.");
        }
        if (!principal.isCompanyActive()) {
            throw new ForbiddenException("This company workspace is currently suspended.");
        }

        userService.recordLogin(principal.getUserId());
        sessionAuthenticator.establish(authentication, httpRequest, httpResponse);
        return userService.getUserResponse(principal.getUserId());
    }

    public UserResponse me() {
        return userService.getUserResponse(currentUser.id());
    }

    public UserResponse changePassword(ChangePasswordRequest request,
                                       HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        CustomUserDetails principal = currentUser.get();
        userService.changePassword(principal.getUserId(), request.currentPassword(), request.newPassword());

        // Re-issue the session identity (new session ID, fresh data) after a credential change.
        UserDetails fresh = userDetailsService.loadUserByUsername(principal.getUsername());
        if (fresh instanceof CredentialsContainer container) {
            container.eraseCredentials();
        }
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                fresh, null, fresh.getAuthorities());
        sessionAuthenticator.establish(authentication, httpRequest, httpResponse);

        return userService.getUserResponse(principal.getUserId());
    }
}
