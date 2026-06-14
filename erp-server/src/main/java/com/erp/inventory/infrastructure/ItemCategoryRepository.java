package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.ItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemCategoryRepository extends JpaRepository<ItemCategory, UUID> {

    List<ItemCategory> findByCompanyId(UUID companyId);

    List<ItemCategory> findByCompanyIdAndParentIdIsNull(UUID companyId);

    Optional<ItemCategory> findByCompanyIdAndCode(UUID companyId, String code);
}
