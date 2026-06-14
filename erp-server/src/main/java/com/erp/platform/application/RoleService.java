package com.erp.platform.application;

import com.erp.platform.domain.Role;
import com.erp.platform.domain.RolePermission;
import com.erp.platform.domain.RolePermissionId;
import com.erp.platform.infrastructure.PermissionRepository;
import com.erp.platform.infrastructure.RolePermissionRepository;
import com.erp.platform.infrastructure.RoleRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final CurrentUser currentUser;

    @HasPermission("platform:manage_roles")
    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        if (roleRepository.findByCompanyIdAndName(currentUser.getCompanyId(), request.name()).isPresent()) {
            throw new IllegalArgumentException("Role '" + request.name() + "' already exists");
        }

        var role = new Role();
        role.setCompanyId(currentUser.getCompanyId());
        role.setName(request.name());
        role.setDescription(request.description());
        role.setCreatedBy(currentUser.getUserId());
        role.setUpdatedBy(currentUser.getUserId());

        return toResponse(roleRepository.save(role));
    }

    @HasPermission("platform:manage_roles")
    @Transactional(readOnly = true)
    public RoleResponse getRole(UUID roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId));
        return toResponse(role);
    }

    @HasPermission("platform:manage_roles")
    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findByCompanyId(currentUser.getCompanyId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @HasPermission("platform:manage_roles")
    @Transactional
    public RoleResponse updateRole(UUID roleId, UpdateRoleRequest request) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId));

        if (request.name() != null)        role.setName(request.name());
        if (request.description() != null) role.setDescription(request.description());
        role.setUpdatedBy(currentUser.getUserId());

        return toResponse(roleRepository.save(role));
    }

    @HasPermission("platform:manage_roles")
    @Transactional
    public void deleteRole(UUID roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId));
        role.setDeleted(true);
        role.setUpdatedBy(currentUser.getUserId());
        roleRepository.save(role);
    }

    @HasPermission("platform:manage_roles")
    @Transactional
    public void assignPermissions(UUID roleId, List<UUID> permissionIds) {
        roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId));

        rolePermissionRepository.deleteByRoleId(roleId);

        List<RolePermission> entries = permissionIds.stream()
                .map(pid -> {
                    var rp = new RolePermission();
                    rp.setId(new RolePermissionId(roleId, pid));
                    return rp;
                })
                .toList();
        rolePermissionRepository.saveAll(entries);
    }

    @HasPermission("platform:manage_roles")
    @Transactional(readOnly = true)
    public Map<String, List<PermissionResponse>> listPermissions() {
        return permissionRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getModule(),
                        Collectors.mapping(
                                p -> new PermissionResponse(p.getId(), p.getModule(), p.getAction(), p.getDescription()),
                                Collectors.toList())));
    }

    // â”€â”€ helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private RoleResponse toResponse(Role role) {
        List<String> permissions = rolePermissionRepository.findByIdRoleId(role.getId()).stream()
                .map(rp -> permissionRepository.findById(rp.getId().getPermissionId()))
                .flatMap(java.util.Optional::stream)
                .map(p -> p.getModule() + ":" + p.getAction())
                .toList();
        return new RoleResponse(role.getId(), role.getCompanyId(), role.getName(), role.getDescription(), permissions);
    }
}
