package com.erp.platform.application;

import com.erp.platform.domain.AppUser;
import com.erp.platform.domain.UserRole;
import com.erp.platform.domain.UserRoleId;
import com.erp.platform.infrastructure.AppUserRepository;
import com.erp.platform.infrastructure.RoleRepository;
import com.erp.platform.infrastructure.UserRoleRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository appUserRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    @HasPermission("platform:manage_users")
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (appUserRepository.findByCompanyIdAndUsername(currentUser.getCompanyId(), request.username()).isPresent()) {
            throw new IllegalArgumentException("Username '" + request.username() + "' already exists");
        }

        var user = new AppUser();
        user.setCompanyId(currentUser.getCompanyId());
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus("active");
        user.setCreatedBy(currentUser.getUserId());
        user.setUpdatedBy(currentUser.getUserId());

        AppUser saved = appUserRepository.save(user);

        if (request.roleIds() != null && !request.roleIds().isEmpty()) {
            saveUserRoles(saved.getId(), request.roleIds());
        }

        return toResponse(saved);
    }

    @HasPermission("platform:manage_users")
    @Transactional(readOnly = true)
    public UserResponse getUser(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        return toResponse(user);
    }

    @HasPermission("platform:manage_users")
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Pageable pageable) {
        Page<AppUser> page = appUserRepository.findByCompanyId(currentUser.getCompanyId(), pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    @HasPermission("platform:manage_users")
    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

        if (request.email() != null)  user.setEmail(request.email());
        if (request.status() != null) user.setStatus(request.status());
        user.setUpdatedBy(currentUser.getUserId());

        return toResponse(appUserRepository.save(user));
    }

    @HasPermission("platform:manage_users")
    @Transactional
    public void deactivateUser(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        user.setDeleted(true);
        user.setUpdatedBy(currentUser.getUserId());
        appUserRepository.save(user);
    }

    @HasPermission("platform:manage_users")
    @Transactional
    public void assignRoles(UUID userId, List<UUID> roleIds) {
        appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        userRoleRepository.deleteByUserId(userId);
        saveUserRoles(userId, roleIds);
    }

    @HasPermission("platform:manage_users")
    @Transactional
    public void revokeRoles(UUID userId, List<UUID> roleIds) {
        appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        userRoleRepository.deleteByUserIdAndRoleIdIn(userId, roleIds);
    }

    @HasPermission("platform:manage_users")
    @Transactional
    public void changePassword(UUID userId, String oldPassword, String newPassword) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedBy(currentUser.getUserId());
        appUserRepository.save(user);
    }

    // â”€â”€ helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private void saveUserRoles(UUID userId, List<UUID> roleIds) {
        List<UserRole> userRoles = roleIds.stream()
                .map(roleId -> {
                    var ur = new UserRole();
                    ur.setId(new UserRoleId(userId, roleId));
                    ur.setAssignedBy(currentUser.getUserId());
                    return ur;
                })
                .toList();
        userRoleRepository.saveAll(userRoles);
    }

    private UserResponse toResponse(AppUser user) {
        List<String> roleNames = userRoleRepository.findByIdUserId(user.getId()).stream()
                .map(ur -> roleRepository.findById(ur.getId().getRoleId()))
                .flatMap(java.util.Optional::stream)
                .map(r -> r.getName())
                .toList();
        return new UserResponse(
                user.getId(), user.getCompanyId(), user.getUsername(),
                user.getEmail(), user.getStatus(), user.getEmployeeId(),
                roleNames, user.getCreatedAt());
    }
}
