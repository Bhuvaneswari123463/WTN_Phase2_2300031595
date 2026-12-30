package com.learnsphere.auth.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.auth.client.UserServiceClient;
import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.dto.request.ChangePasswordRequest;
import com.learnsphere.auth.dto.request.ForgotPasswordRequest;
import com.learnsphere.auth.dto.request.LoginRequest;
import com.learnsphere.auth.dto.request.RegisterRequest;
import com.learnsphere.auth.dto.request.ResetPasswordRequest;
import com.learnsphere.auth.dto.request.UpdateAccountStatusRequest;
import com.learnsphere.auth.dto.request.UpdateInstructorApprovalRequest;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.PasswordResetToken;
import com.learnsphere.auth.entity.RefreshToken;
import com.learnsphere.auth.entity.Role;
import com.learnsphere.auth.exception.AuthException;
import com.learnsphere.auth.repository.AccountRepository;
import com.learnsphere.auth.repository.PasswordResetTokenRepository;
import com.learnsphere.auth.repository.RefreshTokenRepository;
import com.learnsphere.auth.security.JwtTokenService;
import com.learnsphere.auth.service.AuthService;
import com.learnsphere.auth.service.PasswordResetEmailService;
import com.learnsphere.auth.util.AuthCryptoUtil;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private AccountRepository accountRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordResetTokenRepository resetTokenRepository;
    @Mock private PasswordResetEmailService emailService;
    @Mock private UserServiceClient userServiceClient;

    private PasswordEncoder passwordEncoder;
    private AuthProperties props;
    private UserProvisioningCoordinator provisioningCoordinator;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        byte[] keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);

        props = new AuthProperties();
        props.setJwtSecret(Base64.getEncoder().encodeToString(keyBytes));
        props.setJwtIssuer("learnsphere-auth");
        props.setJwtAudience("learnsphere-api");
        props.setAccessExpirationSeconds(900);
        props.setRefreshExpirationSeconds(604800);
        props.setPasswordResetExpirationSeconds(1800);
        props.setInstructorAutoApprove(false);

        passwordEncoder = new BCryptPasswordEncoder(4); // fast cost for unit tests only
        JwtTokenService jwtService = new JwtTokenService(props);
        ReflectionTestUtils.invokeMethod(jwtService, "init");
        provisioningCoordinator = new UserProvisioningCoordinator(userServiceClient, accountRepository);

        authService = new AuthServiceImpl(
                accountRepository,
                refreshTokenRepository,
                resetTokenRepository,
                passwordEncoder,
                jwtService,
                props,
                emailService,
                provisioningCoordinator
        );
    }

    @Test
    void registersStudentWithNormalizedEmailAndProvisionedProfile() {
        when(accountRepository.existsByEmail("alice@learnsphere.test")).thenReturn(false);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthService.AuthResult res = authService.register(
                new RegisterRequest("Alice Student", "  Alice@LearnSphere.Test ", "Strong!Pass1", Role.STUDENT),
                "JUnit");

        assertThat(res.response().accessToken()).isNotBlank();
        assertThat(res.rawRefreshToken()).isNotBlank();
        assertThat(res.response().user().email()).isEqualTo("alice@learnsphere.test");
        assertThat(res.response().user().role()).isEqualTo(Role.STUDENT);
        assertThat(res.response().user().profileProvisioned()).isTrue();
        verify(userServiceClient).upsertProfile(eq(res.response().user().id()), any());
    }

    @Test
    void registersInstructorUnapprovedWhenAutoApproveFalse() {
        when(accountRepository.existsByEmail("prof@learnsphere.test")).thenReturn(false);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthService.AuthResult res = authService.register(
                new RegisterRequest("Prof X", "prof@learnsphere.test", "Strong!Pass1", Role.INSTRUCTOR),
                "JUnit");

        assertThat(res.response().user().role()).isEqualTo(Role.INSTRUCTOR);
        assertThat(res.response().user().instructorApproved()).isFalse();
    }

    @Test
    void rejectsPublicAdminRegistration() {
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Hacker", "h@learnsphere.test", "Strong!Pass1", Role.ADMIN),
                "JUnit"))
                .isInstanceOf(AuthException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void rejectsDuplicateEmail() {
        when(accountRepository.existsByEmail("dup@learnsphere.test")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Dup User", "DUP@learnsphere.test", "Strong!Pass1", Role.STUDENT),
                "JUnit"))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("DUPLICATE_RESOURCE");
    }

    @Test
    void registrationSurvivesUserServiceOutageAndRecoversLater() {
        when(accountRepository.existsByEmail("retry@learnsphere.test")).thenReturn(false);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("user-service unreachable"))
                .doNothing()
                .when(userServiceClient).upsertProfile(any(), any());

        AuthService.AuthResult res = authService.register(
                new RegisterRequest("Retry User", "retry@learnsphere.test", "Strong!Pass1", Role.STUDENT),
                "JUnit");
        assertThat(res.response().user().profileProvisioned()).isFalse();

        Account pending = new Account();
        pending.setId(res.response().user().id());
        pending.setEmail("retry@learnsphere.test");
        pending.setFullName("Retry User");
        pending.setRole(Role.STUDENT);
        pending.setStatus(AccountStatus.ACTIVE);
        pending.setProfileProvisioned(false);
        when(accountRepository.findTop50ByProfileProvisionedFalseOrderByCreatedAtAsc())
                .thenReturn(List.of(pending));

        int recovered = provisioningCoordinator.retryPendingProvisioning();
        assertThat(recovered).isEqualTo(1);
        assertThat(pending.isProfileProvisioned()).isTrue();
    }

    @Test
    void rejectsInvalidCredentialsAndDeactivatedAccounts() {
        Account active = account("a-1", "a@test.com", "Strong!Pass1", Role.STUDENT, AccountStatus.ACTIVE);
        when(accountRepository.findByEmail("a@test.com")).thenReturn(Optional.of(active));

        assertThatThrownBy(() -> authService.login(new LoginRequest("a@test.com", "Wrong!Pass1"), "JUnit"))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("INVALID_CREDENTIALS");

        active.setStatus(AccountStatus.DEACTIVATED);
        assertThatThrownBy(() -> authService.login(new LoginRequest("a@test.com", "Strong!Pass1"), "JUnit"))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("ACCOUNT_DEACTIVATED");
    }

    @Test
    void refreshRotatesTokenAndDetectsReuseRevokingFamily() {
        Account active = account("u-1", "u@test.com", "Strong!Pass1", Role.STUDENT, AccountStatus.ACTIVE);
        String raw = AuthCryptoUtil.generateOpaqueToken(32);
        String hash = AuthCryptoUtil.sha256Hex(raw);
        RefreshToken stored = new RefreshToken();
        stored.setId("rt-1");
        stored.setAccount(active);
        stored.setFamilyId("fam-1");
        stored.setTokenHash(hash);
        stored.setExpiresAt(Instant.now().plusSeconds(600));

        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthService.AuthResult rotated = authService.refresh(raw, "JUnit");
        assertThat(rotated.rawRefreshToken()).isNotEqualTo(raw);
        assertThat(stored.getRevokedAt()).isNotNull();
        assertThat(stored.getReplacedById()).isNotBlank();

        // Replaying the revoked token revokes the entire family
        assertThatThrownBy(() -> authService.refresh(raw, "JUnit"))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("REFRESH_TOKEN_REUSED");
        verify(refreshTokenRepository).revokeFamily(eq("fam-1"), any(Instant.class));
    }

    @Test
    void logoutRevokesTokenFamily() {
        String raw = AuthCryptoUtil.generateOpaqueToken(32);
        String hash = AuthCryptoUtil.sha256Hex(raw);
        RefreshToken stored = new RefreshToken();
        stored.setFamilyId("fam-logout");
        stored.setTokenHash(hash);
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(stored));

        authService.logout(raw);
        verify(refreshTokenRepository).revokeFamily(eq("fam-logout"), any(Instant.class));
    }

    @Test
    void forgotAndResetPasswordEnforceSingleUseAndHashToken() {
        Account active = account("u-2", "u2@test.com", "Old!Pass1", Role.STUDENT, AccountStatus.ACTIVE);
        when(accountRepository.findByEmail("u2@test.com")).thenReturn(Optional.of(active));
        when(resetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.forgotPassword(new ForgotPasswordRequest("u2@test.com"));

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<String> rawCaptor = ArgumentCaptor.forClass(String.class);
        verify(resetTokenRepository).save(tokenCaptor.capture());
        verify(emailService).sendPasswordResetEmail(eq("u2@test.com"), eq("Test User"), rawCaptor.capture());

        PasswordResetToken saved = tokenCaptor.getValue();
        String rawToken = rawCaptor.getValue();
        assertThat(saved.getTokenHash()).isEqualTo(AuthCryptoUtil.sha256Hex(rawToken));
        assertThat(saved.getTokenHash()).isNotEqualTo(rawToken);

        when(resetTokenRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));
        authService.resetPassword(new ResetPasswordRequest(rawToken, "New!Pass2"));

        assertThat(saved.getUsedAt()).isNotNull();
        assertThat(passwordEncoder.matches("New!Pass2", active.getPasswordHash())).isTrue();
        verify(refreshTokenRepository).revokeAllForAccount(eq("u-2"), any(Instant.class));

        // Second use rejected
        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest(rawToken, "New!Pass3")))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("TOKEN_USED");
    }

    @Test
    void forgotPasswordDoesNotEmailUnknownAccount() {
        when(accountRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        authService.forgotPassword(new ForgotPasswordRequest("ghost@test.com"));
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void changePasswordRevokesSessionsAndRejectsWrongCurrentPassword() {
        Account active = account("u-3", "u3@test.com", "Old!Pass1", Role.STUDENT, AccountStatus.ACTIVE);
        when(accountRepository.findById("u-3")).thenReturn(Optional.of(active));

        assertThatThrownBy(() -> authService.changePassword("u-3", new ChangePasswordRequest("Wrong!1", "New!Pass2")))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("INVALID_CREDENTIALS");

        authService.changePassword("u-3", new ChangePasswordRequest("Old!Pass1", "New!Pass2"));
        assertThat(passwordEncoder.matches("New!Pass2", active.getPasswordHash())).isTrue();
        verify(refreshTokenRepository).revokeAllForAccount(eq("u-3"), any(Instant.class));
    }

    @Test
    void adminCannotDeactivateSelfAndCanApproveOnlyInstructors() {
        Account student = account("s-1", "s@test.com", "Strong!Pass1", Role.STUDENT, AccountStatus.ACTIVE);
        when(accountRepository.findById("s-1")).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> authService.updateAccountStatus(
                "admin-1", "admin-1", new UpdateAccountStatusRequest(AccountStatus.DEACTIVATED)))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("INVALID_OPERATION");

        assertThatThrownBy(() -> authService.updateInstructorApproval("s-1", new UpdateInstructorApprovalRequest(true)))
                .isInstanceOf(AuthException.class)
                .extracting("code")
                .isEqualTo("INVALID_OPERATION");
    }

    private Account account(String id, String email, String rawPass, Role role, AccountStatus status) {
        Account a = new Account();
        a.setId(id);
        a.setEmail(email);
        a.setFullName("Test User");
        a.setPasswordHash(passwordEncoder.encode(rawPass));
        a.setRole(role);
        a.setStatus(status);
        a.setProfileProvisioned(true);
        a.setCreatedAt(Instant.now());
        a.setUpdatedAt(Instant.now());
        return a;
    }
}
