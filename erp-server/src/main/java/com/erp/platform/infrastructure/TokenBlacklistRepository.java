package com.erp.platform.infrastructure;

import com.erp.platform.domain.TokenBlacklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklist, UUID> {

    boolean existsByJti(UUID jti);

    void deleteByExpiresAtBefore(Instant threshold);
}
