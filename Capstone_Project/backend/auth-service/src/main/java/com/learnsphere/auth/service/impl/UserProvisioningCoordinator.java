package com.learnsphere.auth.service.impl;

import com.learnsphere.auth.client.UserServiceClient;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.repository.AccountRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProvisioningCoordinator {

    private static final Logger log = LoggerFactory.getLogger(UserProvisioningCoordinator.class);

    private final UserServiceClient userServiceClient;
    private final AccountRepository accountRepository;

    public UserProvisioningCoordinator(
            UserServiceClient userServiceClient,
            AccountRepository accountRepository
    ) {
        this.userServiceClient = userServiceClient;
        this.accountRepository = accountRepository;
    }

    public boolean tryProvisionProfile(Account account) {
        String approvalStatus = account.isInstructorApproved() ? "APPROVED" : "PENDING";
        return tryProvisionProfile(account, approvalStatus, null);
    }

    public boolean tryProvisionProfile(Account account, String approvalStatus, String reviewNote) {
        try {
            userServiceClient.upsertProfile(
                    account.getId(),
                    new UserServiceClient.ProvisionUserPayload(
                            account.getEmail(),
                            account.getFullName(),
                            account.getRole().name(),
                            account.getStatus().name(),
                            account.isInstructorApproved(),
                            approvalStatus,
                            reviewNote
                    )
            );
            account.setProfileProvisioned(true);
            account.setUpdatedAt(Instant.now());
            accountRepository.save(account);
            return true;
        } catch (RuntimeException ex) {
            log.warn("Deferred user profile provisioning for accountId={} due to downstream error: {}",
                    account.getId(), ex.getMessage());
            return false;
        }
    }

    public void trySyncStatus(Account account) {
        trySyncStatus(account, account.isInstructorApproved() ? "APPROVED" : "PENDING", null);
    }

    public void trySyncStatus(Account account, String approvalStatus, String reviewNote) {
        try {
            userServiceClient.syncStatus(
                    account.getId(),
                    new UserServiceClient.SyncUserStatusPayload(
                            account.getStatus().name(),
                            account.isInstructorApproved(),
                            approvalStatus,
                            reviewNote
                    )
            );
        } catch (RuntimeException ex) {
            log.warn("Failed to sync account status to user-service for accountId={}: {}",
                    account.getId(), ex.getMessage());
            account.setProfileProvisioned(false);
            account.setUpdatedAt(Instant.now());
            accountRepository.save(account);
        }
    }

    @Transactional
    public int retryPendingProvisioning() {
        List<Account> pending = accountRepository.findTop50ByProfileProvisionedFalseOrderByCreatedAtAsc();
        int recovered = 0;
        for (Account account : pending) {
            if (tryProvisionProfile(account)) {
                recovered++;
            }
        }
        if (recovered > 0) {
            log.info("Recovered {} deferred user profile provisioning record(s)", recovered);
        }
        return recovered;
    }
}
