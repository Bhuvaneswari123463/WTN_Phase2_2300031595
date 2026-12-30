package com.learnsphere.auth.service.impl;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.dto.request.ChangePasswordRequest;
import com.learnsphere.auth.dto.request.ForgotPasswordRequest;
import com.learnsphere.auth.dto.request.LoginRequest;
import com.learnsphere.auth.dto.request.RegisterRequest;
import com.learnsphere.auth.dto.request.ResetPasswordRequest;
import com.learnsphere.auth.dto.request.UpdateAccountStatusRequest;
import com.learnsphere.auth.dto.request.UpdateInstructorApprovalRequest;
import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.dto.response.AuthResponse;
import com.learnsphere.auth.dto.response.PageResponse;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.PasswordResetToken;
import com.learnsphere.auth.entity.RefreshToken;
import com.learnsphere.auth.entity.Role;
import com.learnsphere.auth.exception.AuthException;
import com.learnsphere.auth.mapper.AccountMapper;
import com.learnsphere.auth.repository.AccountRepository;
import com.learnsphere.auth.repository.PasswordResetTokenRepository;
import com.learnsphere.auth.repository.RefreshTokenRepository;
import com.learnsphere.auth.security.JwtTokenService;
import com.learnsphere.auth.service.AuthService;
import com.learnsphere.auth.service.PasswordResetEmailService;
import com.learnsphere.auth.util.AuthCryptoUtil;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "email", "fullName", "role", "status");

    private final AccountRepository accountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final AuthProperties props;
    private final PasswordResetEmailService emailService;
    private final UserProvisioningCoordinator provisioningCoordinator;

    public AuthServiceImpl(
            AccountRepository accountRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            AuthProperties props,
            PasswordResetEmailService emailService,
            UserProvisioningCoordinator provisioningCoordinator
    ) {
        this.accountRepository = accountRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.props = props;
        this.emailService = emailService;
        this.provisioningCoordinator = provisioningCoordinator;
    }

    @Override
    @Transactional
    public AuthResult register(RegisterRequest request, String userAgent) {
        if (request.role() == Role.ADMIN) {
            throw new AuthException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Public ADMIN registration is forbidden");
        }
        String email = AuthCryptoUtil.normalizeEmail(request.email());
        if (accountRepository.existsByEmail(email)) {
            throw new AuthException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "An account with this email already exists");
        }

        Instant now = Instant.now();
        Account account = new Account();
        account.setId(UUID.randomUUID().toString());
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setFullName(request.fullName().trim());
        account.setRole(request.role());
        account.setStatus(AccountStatus.ACTIVE);
        account.setInstructorApproved(request.role() == Role.INSTRUCTOR && props.isInstructorAutoApprove());
        account.setProfileProvisioned(false);
        account.setLastLoginAt(now);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);

        account = accountRepository.saveAndFlush(account);
        provisioningCoordinator.tryProvisionProfile(account);

        String accessToken = jwtTokenService.generateAccessToken(account);
        String rawRefreshToken = createRefreshToken(account, UUID.randomUUID().toString(), userAgent, now);
        log.info("Registered new accountId={} role={} profileProvisioned={}",
                account.getId(), account.getRole(), account.isProfileProvisioned());

        return new AuthResult(
                new AuthResponse(accessToken, "Bearer", props.getAccessExpirationSeconds(), AccountMapper.toSummary(account)),
                rawRefreshToken
        );
    }

    @Override
    @Transactional
    public AuthResult login(LoginRequest request, String userAgent) {
        String email = AuthCryptoUtil.normalizeEmail(request.email());
        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AuthException(HttpStatus.FORBIDDEN, "ACCOUNT_DEACTIVATED", "This account has been deactivated");
        }

        Instant now = Instant.now();
        account.setLastLoginAt(now);
        account.setUpdatedAt(now);
        account = accountRepository.save(account);

        if (!account.isProfileProvisioned()) {
            provisioningCoordinator.tryProvisionProfile(account);
        }

        String accessToken = jwtTokenService.generateAccessToken(account);
        String rawRefreshToken = createRefreshToken(account, UUID.randomUUID().toString(), userAgent, now);

        return new AuthResult(
                new AuthResponse(accessToken, "Bearer", props.getAccessExpirationSeconds(), AccountMapper.toSummary(account)),
                rawRefreshToken
        );
    }

    @Override
    @Transactional(noRollbackFor = AuthException.class)
    public AuthResult refresh(String rawRefreshToken, String userAgent) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Missing refresh token");
        }
        String hash = AuthCryptoUtil.sha256Hex(rawRefreshToken.trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALID", "Invalid refresh token"));

        Instant now = Instant.now();
        if (existing.getRevokedAt() != null) {
            // Token reuse detected — revoke entire family immediately
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            log.warn("Refresh token reuse detected for accountId={} familyId={}; revoked family",
                    existing.getAccount().getId(), existing.getFamilyId());
            throw new AuthException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED",
                    "Refresh token has already been used or revoked; please sign in again");
        }
        if (existing.getExpiresAt().isBefore(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new AuthException(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED", "Refresh token has expired");
        }

        Account account = existing.getAccount();
        if (account.getStatus() != AccountStatus.ACTIVE) {
            refreshTokenRepository.revokeAllForAccount(account.getId(), now);
            throw new AuthException(HttpStatus.FORBIDDEN, "ACCOUNT_DEACTIVATED", "Account is deactivated");
        }

        String newRawRefresh = AuthCryptoUtil.generateOpaqueToken(48);
        RefreshToken replacement = new RefreshToken();
        replacement.setId(UUID.randomUUID().toString());
        replacement.setAccount(account);
        replacement.setFamilyId(existing.getFamilyId());
        replacement.setTokenHash(AuthCryptoUtil.sha256Hex(newRawRefresh));
        replacement.setExpiresAt(now.plusSeconds(props.getRefreshExpirationSeconds()));
        replacement.setUserAgent(truncate(userAgent, 255));
        replacement.setCreatedAt(now);
        refreshTokenRepository.save(replacement);

        existing.setRevokedAt(now);
        existing.setReplacedById(replacement.getId());
        refreshTokenRepository.save(existing);

        String accessToken = jwtTokenService.generateAccessToken(account);
        return new AuthResult(
                new AuthResponse(accessToken, "Bearer", props.getAccessExpirationSeconds(), AccountMapper.toSummary(account)),
                newRawRefresh
        );
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            return;
        }
        String hash = AuthCryptoUtil.sha256Hex(rawRefreshToken.trim());
        Instant now = Instant.now();
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token ->
                refreshTokenRepository.revokeFamily(token.getFamilyId(), now));
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = AuthCryptoUtil.normalizeEmail(request.email());
        accountRepository.findByEmail(email)
                .filter(account -> account.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(account -> {
                    Instant now = Instant.now();
                    resetTokenRepository.invalidateActiveForAccount(account.getId(), now);

                    String rawToken = AuthCryptoUtil.generateOpaqueToken(32);
                    PasswordResetToken resetToken = new PasswordResetToken();
                    resetToken.setId(UUID.randomUUID().toString());
                    resetToken.setAccount(account);
                    resetToken.setTokenHash(AuthCryptoUtil.sha256Hex(rawToken));
                    resetToken.setExpiresAt(now.plusSeconds(props.getPasswordResetExpirationSeconds()));
                    resetToken.setCreatedAt(now);
                    resetTokenRepository.save(resetToken);

                    emailService.sendPasswordResetEmail(account.getEmail(), account.getFullName(), rawToken);
                });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String hash = AuthCryptoUtil.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "TOKEN_INVALID",
                        "Invalid or expired password reset token"));

        Instant now = Instant.now();
        if (resetToken.getUsedAt() != null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "TOKEN_USED",
                    "This password reset token has already been used");
        }
        if (resetToken.getExpiresAt().isBefore(now)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED",
                    "This password reset token has expired");
        }

        Account account = resetToken.getAccount();
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        account.setUpdatedAt(now);
        accountRepository.save(account);

        resetToken.setUsedAt(now);
        resetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllForAccount(account.getId(), now);
        log.info("Password reset completed and refresh tokens revoked for accountId={}", account.getId());
    }

    @Override
    @Transactional
    public void changePassword(String accountId, ChangePasswordRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Account not found"));

        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "INVALID_CREDENTIALS", "Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "New password must differ from the current password");
        }

        Instant now = Instant.now();
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        account.setUpdatedAt(now);
        accountRepository.save(account);
        refreshTokenRepository.revokeAllForAccount(account.getId(), now);
        log.info("Password changed and refresh tokens revoked for accountId={}", account.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountSummaryResponse getCurrentUser(String accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Account not found"));
        return AccountMapper.toSummary(account);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AccountSummaryResponse> listAccounts(
            Role role, AccountStatus status, String search, int page, int size, String sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Sort resolvedSort = parseSort(sort);
        String trimmedSearch = StringUtils.hasText(search) ? search.trim() : null;

        Page<Account> result = accountRepository.search(role, status, trimmedSearch,
                PageRequest.of(safePage, safeSize, resolvedSort));
        List<AccountSummaryResponse> content = result.getContent().stream()
                .map(AccountMapper::toSummary)
                .toList();
        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast(),
                resolvedSort.toString()
        );
    }

    @Override
    @Transactional
    public AccountSummaryResponse updateAccountStatus(
            String accountId, String actorAdminId, UpdateAccountStatusRequest request) {
        if (accountId.equals(actorAdminId) && request.status() == AccountStatus.DEACTIVATED) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "INVALID_OPERATION",
                    "Administrators cannot deactivate their own account");
        }
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Account not found"));
        Instant now = Instant.now();
        account.setStatus(request.status());
        account.setUpdatedAt(now);
        account = accountRepository.save(account);

        if (request.status() == AccountStatus.DEACTIVATED) {
            refreshTokenRepository.revokeAllForAccount(account.getId(), now);
        }
        provisioningCoordinator.trySyncStatus(account);
        return AccountMapper.toSummary(account);
    }

    @Override
    @Transactional
    public AccountSummaryResponse updateInstructorApproval(
            String accountId, UpdateInstructorApprovalRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Account not found"));
        if (account.getRole() != Role.INSTRUCTOR) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "INVALID_OPERATION",
                    "Instructor approval applies only to INSTRUCTOR accounts");
        }
        String resolvedStatus;
        if (StringUtils.hasText(request.approvalStatus())) {
            resolvedStatus = request.approvalStatus().trim().toUpperCase(java.util.Locale.ROOT);
            if (!Set.of("APPROVED", "REJECTED", "PENDING").contains(resolvedStatus)) {
                throw new AuthException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                        "approvalStatus must be APPROVED, REJECTED, or PENDING");
            }
        } else if (request.approved() != null) {
            resolvedStatus = request.approved() ? "APPROVED" : "REJECTED";
        } else {
            throw new AuthException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Either approved or approvalStatus is required");
        }

        account.setInstructorApproved("APPROVED".equals(resolvedStatus));
        account.setUpdatedAt(Instant.now());
        account = accountRepository.save(account);
        provisioningCoordinator.trySyncStatus(account, resolvedStatus, request.reviewNote());
        return AccountMapper.toSummary(account);
    }

    private String createRefreshToken(Account account, String familyId, String userAgent, Instant now) {
        String raw = AuthCryptoUtil.generateOpaqueToken(48);
        RefreshToken rt = new RefreshToken();
        rt.setId(UUID.randomUUID().toString());
        rt.setAccount(account);
        rt.setFamilyId(familyId);
        rt.setTokenHash(AuthCryptoUtil.sha256Hex(raw));
        rt.setExpiresAt(now.plusSeconds(props.getRefreshExpirationSeconds()));
        rt.setUserAgent(truncate(userAgent, 255));
        rt.setCreatedAt(now);
        refreshTokenRepository.save(rt);
        return raw;
    }

    private Sort parseSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            field = "createdAt";
        }
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }

    private String truncate(String val, int max) {
        if (val == null) {
            return null;
        }
        return val.length() <= max ? val : val.substring(0, max);
    }
}
