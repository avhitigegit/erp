package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.Store;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoreRepository extends JpaRepository<Store, UUID> {

    List<Store> findByCompanyId(UUID companyId);

    Optional<Store> findByCompanyIdAndCode(UUID companyId, String code);

    Optional<Store> findByCompanyIdAndId(UUID companyId, UUID id);
}
