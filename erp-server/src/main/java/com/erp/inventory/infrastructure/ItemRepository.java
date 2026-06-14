package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID>,
        JpaSpecificationExecutor<Item> {

    Optional<Item> findByCompanyIdAndCode(UUID companyId, String code);

    Page<Item> findByCompanyId(UUID companyId, Pageable pageable);

    List<Item> findByCompanyIdAndStatus(UUID companyId, String status);
}
