package com.erp.platform.infrastructure;

import com.erp.platform.domain.ProjectSite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProjectSiteRepository extends JpaRepository<ProjectSite, UUID> {

    List<ProjectSite> findByCompanyIdAndStatus(UUID companyId, String status);

    List<ProjectSite> findByCompanyId(UUID companyId);

    java.util.Optional<ProjectSite> findByCompanyIdAndCode(UUID companyId, String code);
}
