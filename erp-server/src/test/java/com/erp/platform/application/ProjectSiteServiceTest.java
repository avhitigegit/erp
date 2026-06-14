package com.erp.platform.application;

import com.erp.platform.domain.ProjectSite;
import com.erp.platform.infrastructure.ProjectSiteRepository;
import com.erp.platform.web.dto.ProjectSiteRequest;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ProjectSiteServiceTest {

    @Mock ProjectSiteRepository repo;
    @Mock CurrentUser currentUser;

    @InjectMocks ProjectSiteService service;

    private final UUID companyId = UUID.randomUUID();
    private final UUID userId    = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.getCompanyId()).thenReturn(companyId);
        lenient().when(currentUser.getUserId()).thenReturn(userId);
    }

    // ── create ────────────────────────────────────────────────────────────────────

    @Test
    void create_savesAndReturnsSiteDto() {
        when(repo.findByCompanyIdAndCode(companyId, "HQ")).thenReturn(Optional.empty());
        when(repo.save(any())).thenAnswer(inv -> {
            ProjectSite s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        var result = service.create(new ProjectSiteRequest("HQ", "Head Office", "office", "active"));

        assertThat(result.code()).isEqualTo("HQ");
        assertThat(result.name()).isEqualTo("Head Office");
        assertThat(result.status()).isEqualTo("active");
        assertThat(result.companyId()).isEqualTo(companyId);
    }

    @Test
    void create_defaultsStatusToActive_whenNullProvided() {
        when(repo.findByCompanyIdAndCode(companyId, "SITE1")).thenReturn(Optional.empty());
        when(repo.save(any())).thenAnswer(inv -> {
            ProjectSite s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        var result = service.create(new ProjectSiteRequest("SITE1", "Site 1", "exploration_site", null));

        assertThat(result.status()).isEqualTo("active");
    }

    @Test
    void create_throwsIllegalArgument_whenCodeAlreadyExists() {
        when(repo.findByCompanyIdAndCode(companyId, "HQ")).thenReturn(Optional.of(site("HQ")));

        assertThatThrownBy(() ->
                service.create(new ProjectSiteRequest("HQ", "Duplicate", "office", "active")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HQ");
    }

    // ── get ───────────────────────────────────────────────────────────────────────

    @Test
    void get_returnsDto_whenSiteExistsAndBelongsToCompany() {
        ProjectSite s = site("MINE1");
        when(repo.findById(s.getId())).thenReturn(Optional.of(s));

        var result = service.get(s.getId());

        assertThat(result.code()).isEqualTo("MINE1");
        assertThat(result.companyId()).isEqualTo(companyId);
    }

    @Test
    void get_throwsEntityNotFound_whenSiteNotFound() {
        UUID unknown = UUID.randomUUID();
        when(repo.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(unknown))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void get_throwsEntityNotFound_whenSiteBelongsToDifferentCompany() {
        ProjectSite s = site("MINE1");
        s.setCompanyId(UUID.randomUUID());  // different company
        when(repo.findById(s.getId())).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service.get(s.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    // ── update ────────────────────────────────────────────────────────────────────

    @Test
    void update_updatesFields_andReturnsSavedDto() {
        ProjectSite existing = site("OLD");
        when(repo.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repo.save(existing)).thenReturn(existing);

        var result = service.update(existing.getId(),
                new ProjectSiteRequest("NEW", "New Name", "project", "inactive"));

        assertThat(result.code()).isEqualTo("NEW");
        assertThat(result.name()).isEqualTo("New Name");
        assertThat(result.status()).isEqualTo("inactive");
        verify(repo).save(existing);
    }

    // ── delete ────────────────────────────────────────────────────────────────────

    @Test
    void delete_setsDeletedFlag() {
        ProjectSite s = site("MINE1");
        when(repo.findById(s.getId())).thenReturn(Optional.of(s));
        when(repo.save(s)).thenReturn(s);

        service.delete(s.getId());

        assertThat(s.isDeleted()).isTrue();
        verify(repo).save(s);
    }

    // ── list ──────────────────────────────────────────────────────────────────────

    @Test
    void listAll_returnsDtosForCompany() {
        when(repo.findByCompanyId(companyId))
                .thenReturn(List.of(site("SITE1"), site("SITE2")));

        var result = service.listAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting("code").containsExactly("SITE1", "SITE2");
    }

    @Test
    void listActive_returnsOnlyActiveSites() {
        when(repo.findByCompanyIdAndStatus(companyId, "active"))
                .thenReturn(List.of(site("ACTIVE1")));

        var result = service.listActive();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).code()).isEqualTo("ACTIVE1");
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    private ProjectSite site(String code) {
        ProjectSite s = new ProjectSite();
        s.setId(UUID.randomUUID());
        s.setCompanyId(companyId);
        s.setCode(code);
        s.setName(code + " Name");
        s.setType("office");
        s.setStatus("active");
        s.setDeleted(false);
        return s;
    }
}
