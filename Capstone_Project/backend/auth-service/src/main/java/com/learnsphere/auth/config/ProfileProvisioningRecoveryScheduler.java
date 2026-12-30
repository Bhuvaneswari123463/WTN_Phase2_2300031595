package com.learnsphere.auth.config;

import com.learnsphere.auth.service.impl.UserProvisioningCoordinator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "learnsphere.auth.provisioning-retry-enabled", havingValue = "true", matchIfMissing = true)
public class ProfileProvisioningRecoveryScheduler {

    private final UserProvisioningCoordinator coordinator;

    public ProfileProvisioningRecoveryScheduler(UserProvisioningCoordinator coordinator) {
        this.coordinator = coordinator;
    }

    @Scheduled(fixedDelayString = "${learnsphere.auth.provisioning-retry-ms:60000}", initialDelay = 30000)
    public void runRecovery() {
        coordinator.retryPendingProvisioning();
    }
}
