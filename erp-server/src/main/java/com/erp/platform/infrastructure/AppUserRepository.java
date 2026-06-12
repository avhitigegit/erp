package com.erp.platform.infrastructure;

import com.erp.platform.domain.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByCompanyIdAndUsername(UUID companyId, String username);

    Optional<AppUser> findByCompanyIdAndEmail(UUID companyId, String email);

    Optional<AppUser> findFirstByUsername(String username);

    Page<AppUser> findByCompanyId(UUID companyId, Pageable pageable);
}
