package com.erp.platform.application;

import com.erp.platform.domain.ProjectSite;
import com.erp.platform.infrastructure.ProjectSiteRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.ProjectSiteRequest;
import com.erp.platform.web.dto.ProjectSiteResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectSiteService {

    private final ProjectSiteRepository repo;
    private final CurrentUser currentUser;

    public List<ProjectSiteResponse> listAll() {
        return repo.findByCompanyId(currentUser.getCompanyId())
                .stream().map(this::toDto).toList();
    }

    public List<ProjectSiteResponse> listActive() {
        return repo.findByCompanyIdAndStatus(currentUser.getCompanyId(), "active")
                .stream().map(this::toDto).toList();
    }

    public ProjectSiteResponse get(UUID id) {
        return toDto(findOwned(id));
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public ProjectSiteResponse create(ProjectSiteRequest request) {
        UUID companyId = currentUser.getCompanyId();
        if (repo.findByCompanyIdAndCode(companyId, request.code()).isPresent()) {
            throw new IllegalArgumentException("Project/site code already exists: " + request.code());
        }
        ProjectSite site = new ProjectSite();
        site.setCompanyId(companyId);
        site.setCode(request.code());
        site.setName(request.name());
        site.setType(request.type());
        site.setStatus(request.status() != null ? request.status() : "active");
        site.setCreatedBy(currentUser.getUserId());
        return toDto(repo.save(site));
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public ProjectSiteResponse update(UUID id, ProjectSiteRequest request) {
        ProjectSite site = findOwned(id);
        if (!site.getCode().equals(request.code())) {
            UUID companyId = currentUser.getCompanyId();
            repo.findByCompanyIdAndCode(companyId, request.code())
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(id)) {
                            throw new IllegalArgumentException(
                                    "Project/site code already exists: " + request.code());
                        }
                    });
        }
        site.setCode(request.code());
        site.setName(request.name());
        site.setType(request.type());
        if (request.status() != null) site.setStatus(request.status());
        site.setUpdatedBy(currentUser.getUserId());
        return toDto(repo.save(site));
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public void delete(UUID id) {
        ProjectSite site = findOwned(id);
        site.setDeleted(true);
        repo.save(site);
    }

    private ProjectSite findOwned(UUID id) {
        ProjectSite site = repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Project/site not found: " + id));
        if (!site.getCompanyId().equals(currentUser.getCompanyId())) {
            throw new EntityNotFoundException("Project/site not found: " + id);
        }
        return site;
    }

    private ProjectSiteResponse toDto(ProjectSite s) {
        return new ProjectSiteResponse(
                s.getId(), s.getCompanyId(), s.getCode(),
                s.getName(), s.getType(), s.getStatus());
    }
}
