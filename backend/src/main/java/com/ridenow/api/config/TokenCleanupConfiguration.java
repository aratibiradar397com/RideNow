package com.ridenow.api.config;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.repository.RevokedTokenRepository;

import java.time.Instant;

@EnableScheduling
@Component
public class TokenCleanupConfiguration {
    private final RevokedTokenRepository revokedTokenRepository;

    public TokenCleanupConfiguration(RevokedTokenRepository revokedTokenRepository) {
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Scheduled(fixedDelayString = "${ridenow.security.token-cleanup-ms:3600000}")
    @Transactional
    public void removeExpiredRevokedTokens() {
        revokedTokenRepository.deleteAllExpired(Instant.now());
    }
}
