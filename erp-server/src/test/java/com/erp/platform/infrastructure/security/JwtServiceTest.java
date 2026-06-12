package com.erp.platform.infrastructure.security;

import com.erp.platform.domain.AppUser;
import com.erp.platform.infrastructure.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;
    private AppUser user;

    @BeforeEach
    void setUp() {
        var props = new JwtProperties();
        props.setSecret("test-secret-must-be-at-least-32-bytes!!");  // 41 bytes
        props.setAccessTokenExpiryMs(900_000L);
        props.setRefreshTokenExpiryMs(86_400_000L);

        jwtService = new JwtService(props);

        user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setCompanyId(UUID.randomUUID());
        user.setUsername("testuser");
        user.setPasswordHash("irrelevant");
        user.setStatus("active");
    }

    @Test
    void accessToken_isValid_and_claimsAreCorrect() {
        var permissions = List.of("procurement:create_pr", "inventory:receive_goods");
        String token = jwtService.generateAccessToken(user, permissions);

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId());
        assertThat(jwtService.extractCompanyId(token)).isEqualTo(user.getCompanyId());
        assertThat(jwtService.extractPermissions(token)).containsExactlyElementsOf(permissions);
        assertThat(jwtService.extractJti(token)).isNotNull();
    }

    @Test
    void refreshToken_isValid_and_subjectIsUserId() {
        String token = jwtService.generateRefreshToken(user);

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId());
        assertThat(jwtService.extractJti(token)).isNotNull();
    }

    @Test
    void invalidToken_returnsNotValid() {
        assertThat(jwtService.validateToken("not.a.jwt")).isFalse();
        assertThat(jwtService.validateToken("")).isFalse();
    }

    @Test
    void expiredToken_returnsNotValid() {
        var props = new JwtProperties();
        props.setSecret("test-secret-must-be-at-least-32-bytes!!");
        props.setAccessTokenExpiryMs(-1000L);   // already expired
        props.setRefreshTokenExpiryMs(86_400_000L);

        var expiredService = new JwtService(props);
        String token = expiredService.generateAccessToken(user, List.of());

        assertThat(jwtService.validateToken(token)).isFalse();
    }

    @Test
    void shortSecret_throwsOnConstruction() {
        var props = new JwtProperties();
        props.setSecret("tooshort");  // < 32 bytes

        assertThatThrownBy(() -> new JwtService(props))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
