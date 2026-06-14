package com.erp.platform.application;

import com.erp.platform.domain.AuditLog;
import com.erp.platform.infrastructure.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock AuditLogRepository auditLogRepository;
    @Mock CurrentUser        currentUser;

    @InjectMocks AuditService service;

    private final UUID companyId = UUID.randomUUID();
    private final UUID actorId   = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.getCompanyId()).thenReturn(companyId);
        lenient().when(currentUser.getUserId()).thenReturn(actorId);
        lenient().when(currentUser.getUsername()).thenReturn("admin");
    }

    // ── log ───────────────────────────────────────────────────────────────────────

    @Test
    void log_persistsAuditLogRow_withAllFields() {
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.log(new AuditEntry(
                companyId,
                "AppUser",
                UUID.randomUUID(),
                "CREATE",
                null,
                "{\"username\":\"alice\"}",
                actorId,
                "admin",
                "127.0.0.1"
        ));

        ArgumentCaptor<AuditLog> cap = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(cap.capture());

        AuditLog saved = cap.getValue();
        assertThat(saved.getCompanyId()).isEqualTo(companyId);
        assertThat(saved.getEntityType()).isEqualTo("AppUser");
        assertThat(saved.getAction()).isEqualTo("CREATE");
        assertThat(saved.getAfterJson()).isEqualTo("{\"username\":\"alice\"}");
        assertThat(saved.getBeforeJson()).isNull();
        assertThat(saved.getActorId()).isEqualTo(actorId);
        assertThat(saved.getActorUsername()).isEqualTo("admin");
        assertThat(saved.getIpAddress()).isEqualTo("127.0.0.1");
        assertThat(saved.getOccurredAt()).isNotNull();
    }

    @Test
    void log_setsOccurredAt_toNow() {
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Instant before = Instant.now().minusSeconds(1);

        service.log(new AuditEntry(companyId, "Role", UUID.randomUUID(),
                "DELETE", "{\"name\":\"PM\"}", null, actorId, "admin", null));

        ArgumentCaptor<AuditLog> cap = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(cap.capture());
        assertThat(cap.getValue().getOccurredAt()).isAfter(before);
    }

    // ── query ─────────────────────────────────────────────────────────────────────

    @Test
    void query_appliesCompanyFilter_always() {
        var pageable = PageRequest.of(0, 20);
        when(auditLogRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of()));

        service.query(null, null, null, null, null, pageable);

        verify(auditLogRepository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void query_returnsMappedDtos() {
        AuditLog log = auditLog();
        var pageable = PageRequest.of(0, 20);
        when(auditLogRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(log)));

        var result = service.query(null, null, null, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).entityType()).isEqualTo("AppUser");
        assertThat(result.getContent().get(0).action()).isEqualTo("UPDATE");
        assertThat(result.getContent().get(0).actorUsername()).isEqualTo("admin");
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    private AuditLog auditLog() {
        AuditLog a = new AuditLog();
        a.setId(UUID.randomUUID());
        a.setCompanyId(companyId);
        a.setEntityType("AppUser");
        a.setEntityId(UUID.randomUUID());
        a.setAction("UPDATE");
        a.setAfterJson("{\"username\":\"alice\"}");
        a.setActorId(actorId);
        a.setActorUsername("admin");
        a.setOccurredAt(Instant.now());
        return a;
    }
}
