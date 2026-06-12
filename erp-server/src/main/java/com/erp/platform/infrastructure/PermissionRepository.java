package com.erp.platform.infrastructure;

import com.erp.platform.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    List<Permission> findByModule(String module);

    @Query(value = """
            SELECT p.* FROM platform.permission p
            INNER JOIN platform.role_permission rp ON rp.permission_id = p.id
            INNER JOIN platform.user_role ur ON ur.role_id = rp.role_id
            WHERE ur.user_id = :userId
            """, nativeQuery = true)
    List<Permission> findByUserId(@Param("userId") UUID userId);
}
