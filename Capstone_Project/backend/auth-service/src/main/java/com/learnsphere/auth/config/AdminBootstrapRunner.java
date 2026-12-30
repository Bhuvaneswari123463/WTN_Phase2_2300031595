package com.learnsphere.auth.config;

import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import com.learnsphere.auth.repository.AccountRepository;
import com.learnsphere.auth.service.impl.UserProvisioningCoordinator;
import com.learnsphere.auth.util.AuthCryptoUtil;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AuthProperties props;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserProvisioningCoordinator provisioningCoordinator;

    public AdminBootstrapRunner(
            AuthProperties props,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            UserProvisioningCoordinator provisioningCoordinator
    ) {
        this.props = props;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.provisioningCoordinator = provisioningCoordinator;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = AuthCryptoUtil.normalizeEmail(props.getAdminBootstrapEmail());
        String password = props.getAdminBootstrapPassword();
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.info("Admin bootstrap skipped (ADMIN_BOOTSTRAP_EMAIL / ADMIN_BOOTSTRAP_PASSWORD not set)");
            return;
        }
        if (password.startsWith("CHANGE_ME")) {
            log.warn("Admin bootstrap skipped because ADMIN_BOOTSTRAP_PASSWORD still holds a placeholder value");
            return;
        }
        if (accountRepository.existsByEmail(email)) {
            log.info("Admin bootstrap account already exists; skipping creation");
            return;
        }

        Instant now = Instant.now();
        Account admin = new Account();
        admin.setId(UUID.randomUUID().toString());
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName(StringUtils.hasText(props.getAdminBootstrapName())
                ? props.getAdminBootstrapName().trim()
                : "Platform Administrator");
        admin.setRole(Role.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setInstructorApproved(false);
        admin.setProfileProvisioned(false);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin = accountRepository.saveAndFlush(admin);

        provisioningCoordinator.tryProvisionProfile(admin);
        log.info("Bootstrap ADMIN account created (accountId={})", admin.getId());
    }
}
