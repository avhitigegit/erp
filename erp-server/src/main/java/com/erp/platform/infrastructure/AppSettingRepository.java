package com.erp.platform.infrastructure;

import com.erp.platform.domain.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppSettingRepository extends JpaRepository<AppSetting, UUID> {

    Optional<AppSetting> findByCompanyIdAndKey(UUID companyId, String key);

    List<AppSetting> findByCompanyId(UUID companyId);
}
