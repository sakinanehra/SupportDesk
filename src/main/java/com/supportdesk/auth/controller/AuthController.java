package com.supportdesk.auth.controller;

import com.supportdesk.auth.dto.ChangePasswordRequest;
import com.supportdesk.auth.dto.CsrfInfo;
import com.supportdesk.auth.dto.CustomerRegistrationRequest;
import com.supportdesk.auth.dto.LoginRequest;
import com.supportdesk.auth.service.AuthService;
import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Logout is handled by Spring Security itself (POST /api/auth/logout, configured in SecurityConfig). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody CustomerRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created. You can now sign in.", authService.registerCustomer(request)));
    }

    @PostMapping("/login")
    public ApiResponse<UserResponse> login(@Valid @RequestBody LoginRequest request,
                                           HttpServletRequest httpRequest,
                                           HttpServletResponse httpResponse) {
        return ApiResponse.ok("Login successful.", authService.login(request, httpRequest, httpResponse));
    }

    @PostMapping("/change-password")
    public ApiResponse<UserResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                    HttpServletRequest httpRequest,
                                                    HttpServletResponse httpResponse) {
        return ApiResponse.ok("Password changed successfully.",
                authService.changePassword(request, httpRequest, httpResponse));
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me() {
        return ApiResponse.ok(authService.me());
    }

    /** Public helper: returns the CSRF token (and makes sure the XSRF-TOKEN cookie is set). */
    @GetMapping("/csrf")
    public ApiResponse<CsrfInfo> csrf(CsrfToken token) {
        return ApiResponse.ok(new CsrfInfo(token.getHeaderName(), token.getParameterName(), token.getToken()));
    }
}
