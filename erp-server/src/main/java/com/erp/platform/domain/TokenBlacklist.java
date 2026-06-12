package com.erp.platform.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "token_blacklist", schema = "platform")
@Getter
@Setter
@NoArgsConstructor
public class TokenBlacklist {

    @Id
    private UUID jti;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public TokenBlacklist(UUID jti, Instant expiresAt) {
        this.jti = jti;
        this.expiresAt = expiresAt;
    }
}
