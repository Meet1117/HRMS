package com.meetech.hrms.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import com.meetech.hrms.auth.dto.ChangePasswordRequest;
import com.meetech.hrms.auth.dto.CurrentUserResponse;
import com.meetech.hrms.auth.dto.ForgotPasswordRequest;
import com.meetech.hrms.auth.dto.LoginRequest;
import com.meetech.hrms.auth.dto.ResetPasswordRequest;
import com.meetech.hrms.auth.service.AuthService;
import com.meetech.hrms.auth.service.PasswordResetService;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.security.SessionLoginHandler;
import com.meetech.hrms.common.security.UserSessionManager;
import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.common.web.ClientIp;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login, logout, current user and password endpoints. Login/forgot/reset are public; the rest
 * only need a session – permission codes start with Step 2.
 */
@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    static final String FORGOT_PASSWORD_MESSAGE = "If an account exists for these details, we've emailed a "
            + "reset link. It expires in 30 minutes.";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final SessionLoginHandler sessionLoginHandler;
    private final UserSessionManager userSessionManager;

    @Operation(summary = "Sign in with email or employee code + password")
    @PostMapping("/login")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        CurrentUser user = authService.authenticate(request.username(), request.password(),
                ClientIp.of(httpRequest), httpRequest.getHeader(HttpHeaders.USER_AGENT));
        sessionLoginHandler.signIn(user, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success(authService.getCurrentUser(user.id()), "Signed in"));
    }

    @Operation(summary = "Sign out of this session")
    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        sessionLoginHandler.signOut(httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success(null, "Signed out"));
    }

    @Operation(summary = "The logged-in user")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> me(@AuthenticationPrincipal CurrentUser user) {
        return ResponseEntity.ok(ApiResponse.success(authService.getCurrentUser(user.id())));
    }

    @Operation(summary = "Change own password (also signs out other sessions)")
    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> changePassword(
            @AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        CurrentUser updated = authService.changePassword(user.id(), request);
        sessionLoginHandler.signIn(updated, httpRequest, httpResponse);
        userSessionManager.expireSessionsExcept(updated.id(), httpRequest.getSession().getId());
        return ResponseEntity.ok(ApiResponse.success(authService.getCurrentUser(updated.id()), "Password changed"));
    }

    @Operation(summary = "Email a password reset link (same answer whether or not the account exists)")
    @PostMapping("/forgot-password")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.username());
        return ResponseEntity.ok(ApiResponse.success(null, FORGOT_PASSWORD_MESSAGE));
    }

    @Operation(summary = "Set a new password with the token from the reset email")
    @PostMapping("/reset-password")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.success(null, "Password reset. You can now sign in."));
    }
}
