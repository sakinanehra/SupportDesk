package com.supportdesk.user.controller;

import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.common.api.PageResponse;
import com.supportdesk.user.dto.CreateUserRequest;
import com.supportdesk.user.dto.CreatedUserResponse;
import com.supportdesk.user.dto.ResetPasswordResponse;
import com.supportdesk.user.dto.UpdateUserRequest;
import com.supportdesk.user.dto.UserSummaryResponse;
import com.supportdesk.user.entity.Role;
import com.supportdesk.user.entity.UserStatus;
import com.supportdesk.user.service.UserAdminService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Team management. Every endpoint here is for Company Admins only. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('COMPANY_ADMIN')")
public class UserController {

    private final UserAdminService userAdminService;

    public UserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public ApiResponse<PageResponse<UserSummaryResponse>> list(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(name = "q", required = false) String text,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userAdminService.list(role, status, text, page, size));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CreatedUserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Team member created. Share the temporary password securely.",
                        userAdminService.create(request)));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserSummaryResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.ok("User updated.", userAdminService.update(id, request));
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<ResetPasswordResponse> resetPassword(@PathVariable Long id) {
        return ApiResponse.ok("Temporary password generated. The user must change it at the next sign-in.",
                userAdminService.resetPassword(id));
    }
}
