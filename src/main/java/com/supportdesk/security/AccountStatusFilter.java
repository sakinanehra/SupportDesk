package com.supportdesk.security;

import com.supportdesk.user.dto.AccountState;
import com.supportdesk.user.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * Runs on every authenticated /api request and re-checks the account in the database:
 *  - user deactivated or deleted        -> session ended (401)
 *  - company suspended (BR-013)         -> session ended (403)
 *  - temporary password still in place  -> only the password-change endpoints are allowed (403)
 * Checking the database (instead of trusting the session) makes changes take effect immediately.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_WHILE_PASSWORD_CHANGE_PENDING = Set.of(
            "/api/auth/me",
            "/api/auth/change-password",
            "/api/auth/logout",
            "/api/auth/csrf");

    private final UserService userService;
    private final SecurityErrorWriter errorWriter;

    public AccountStatusFilter(UserService userService, SecurityErrorWriter errorWriter) {
        this.userService = userService;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            Optional<AccountState> state = userService.findAccountState(principal.getUserId());

            if (state.isEmpty() || !state.get().userActive()) {
                terminateSession(request);
                errorWriter.writeError(response, HttpStatus.UNAUTHORIZED,
                        "Your session is no longer valid. Please sign in again.");
                return;
            }
            if (!state.get().companyActive()) {
                terminateSession(request);
                errorWriter.writeError(response, HttpStatus.FORBIDDEN,
                        "This company workspace is currently suspended.");
                return;
            }
            if (state.get().mustChangePassword()
                    && !ALLOWED_WHILE_PASSWORD_CHANGE_PENDING.contains(request.getRequestURI())) {
                errorWriter.writeError(response, HttpStatus.FORBIDDEN,
                        "You must change your temporary password before continuing.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void terminateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
