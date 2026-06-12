package com.erp.platform.application;

import com.erp.platform.domain.AppUser;
import com.erp.platform.domain.TokenBlacklist;
import com.erp.platform.infrastructure.AppUserRepository;
import com.erp.platform.infrastructure.PermissionRepository;
import com.erp.platform.infrastructure.TokenBlacklistRepository;
import com.erp.platform.infrastructure.security.JwtService;
import com.erp.platform.web.dto.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PermissionRepository permissionRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public LoginResponse login(String username, String password) {
        AppUser user = appUserRepository.findFirstByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!"active".equals(user.getStatus())) {
            throw new DisabledException("Account is disabled");
        }

        List<String> permissions = loadPermissions(user);
        return buildResponse(user, permissions);
    }

    @Transactional
    public LoginResponse refresh(String refreshToken) {
        if (!jwtService.validateToken(refreshToken)) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        var jti = jwtService.extractJti(refreshToken);
        if (tokenBlacklistRepository.existsByJti(jti)) {
            throw new BadCredentialsException("Refresh token has been revoked");
        }

        var userId = jwtService.extractUserId(refreshToken);
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        // Rotate: blacklist the used refresh token
        tokenBlacklistRepository.save(
                new TokenBlacklist(jti, jwtService.extractExpiration(refreshToken)));

        List<String> permissions = loadPermissions(user);
        return buildResponse(user, permissions);
    }

    @Transactional
    public void logout(String refreshToken) {
        if (!jwtService.validateToken(refreshToken)) {
            return; // already expired — nothing to do
        }
        var jti = jwtService.extractJti(refreshToken);
        if (!tokenBlacklistRepository.existsByJti(jti)) {
            tokenBlacklistRepository.save(
                    new TokenBlacklist(jti, jwtService.extractExpiration(refreshToken)));
        }
    }

    private LoginResponse buildResponse(AppUser user, List<String> permissions) {
        String accessToken  = jwtService.generateAccessToken(user, permissions);
        String refreshToken = jwtService.generateRefreshToken(user);
        return new LoginResponse(
                accessToken, refreshToken,
                user.getId(), user.getUsername(), user.getCompanyId(), permissions);
    }

    private List<String> loadPermissions(AppUser user) {
        return permissionRepository.findByUserId(user.getId())
                .stream()
                .map(p -> p.getModule() + ":" + p.getAction())
                .distinct()
                .toList();
    }
}
