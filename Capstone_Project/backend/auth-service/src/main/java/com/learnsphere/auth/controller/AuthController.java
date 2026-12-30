package com.learnsphere.auth.controller;

import com.learnsphere.auth.dto.request.ChangePasswordRequest;
import com.learnsphere.auth.dto.request.ForgotPasswordRequest;
import com.learnsphere.auth.dto.request.LoginRequest;
import com.learnsphere.auth.dto.request.RefreshRequest;
import com.learnsphere.auth.dto.request.RegisterRequest;
import com.learnsphere.auth.dto.request.ResetPasswordRequest;
import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.dto.response.AuthResponse;
import com.learnsphere.auth.dto.response.MessageResponse;
import com.learnsphere.auth.exception.AuthException;
import com.learnsphere.auth.security.CookieService;
import com.learnsphere.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login, session rotation, and password management")
public class AuthController {

    private final AuthService authService;
    private final CookieService cookieService;

    public AuthController(AuthService authService, CookieService cookieService) {
        this.authService = authService;
        this.cookieService = cookieService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new STUDENT or INSTRUCTOR account (public ADMIN registration forbidden)")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthService.AuthResult result = authService.register(request, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        cookieService.attachSessionCookies(httpResponse, result.rawRefreshToken());
        return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthService.AuthResult result = authService.login(request, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        cookieService.attachSessionCookies(httpResponse, result.rawRefreshToken());
        return ResponseEntity.ok(result.response());
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a fresh access token")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody(required = false) RefreshRequest body,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String cookieToken = cookieService.readCookie(httpRequest, CookieService.REFRESH_COOKIE_NAME);
        String token;
        if (StringUtils.hasText(cookieToken)) {
            if (!cookieService.isValidDoubleSubmitCsrf(httpRequest)) {
                throw new AuthException(HttpStatus.FORBIDDEN, "CSRF_INVALID", "Invalid or missing CSRF token");
            }
            token = cookieToken;
        } else {
            token = body != null ? body.refreshToken() : null;
        }
        AuthService.AuthResult result = authService.refresh(token, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        cookieService.attachSessionCookies(httpResponse, result.rawRefreshToken());
        return ResponseEntity.ok(result.response());
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token family and clear session cookies")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody(required = false) RefreshRequest body,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String cookieToken = cookieService.readCookie(httpRequest, CookieService.REFRESH_COOKIE_NAME);
        if (StringUtils.hasText(cookieToken)) {
            if (!cookieService.isValidDoubleSubmitCsrf(httpRequest)) {
                throw new AuthException(HttpStatus.FORBIDDEN, "CSRF_INVALID", "Invalid or missing CSRF token");
            }
            authService.logout(cookieToken);
        } else if (body != null && StringUtils.hasText(body.refreshToken())) {
            authService.logout(body.refreshToken());
        }
        cookieService.clearSessionCookies(httpResponse);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset email (always returns uniform message)")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new MessageResponse(
                "If an active account exists for that email address, a password reset link has been sent."));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using a single-use expiring reset token")
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletResponse httpResponse
    ) {
        authService.resetPassword(request);
        cookieService.clearSessionCookies(httpResponse);
        return ResponseEntity.ok(new MessageResponse("Password has been reset. Please sign in with your new password."));
    }

    @PutMapping("/change-password")
    @Operation(summary = "Change password for the currently authenticated user")
    public ResponseEntity<MessageResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication,
            HttpServletResponse httpResponse
    ) {
        authService.changePassword(authentication.getName(), request);
        cookieService.clearSessionCookies(httpResponse);
        return ResponseEntity.ok(new MessageResponse("Password updated successfully. Please sign in again."));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user's account summary")
    public ResponseEntity<AccountSummaryResponse> me(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
    }
}
