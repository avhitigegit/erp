package com.erp.platform.application;

import com.erp.platform.domain.DocumentSequence;
import com.erp.platform.infrastructure.DocumentSequenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentSequenceServiceTest {

    @Mock DocumentSequenceRepository repo;
    @Mock CurrentUser currentUser;

    @InjectMocks DocumentSequenceService service;

    private final UUID companyId = UUID.randomUUID();
    private final int currentYear = LocalDate.now().getYear();

    @BeforeEach
    void setUp() {
        when(currentUser.getCompanyId()).thenReturn(companyId);
    }

    // ── year-reset sequences ─────────────────────────────────────────────────────

    @Test
    void nextNumber_formatsWithYearAndFourDigits_whenYearResetTrue() {
        DocumentSequence seq = sequence("PR", 1, true, currentYear);
        when(repo.findByCompanyIdAndDocType(companyId, "PURCHASE_REQUISITION"))
                .thenReturn(Optional.of(seq));
        when(repo.save(seq)).thenReturn(seq);

        String result = service.nextNumber("PURCHASE_REQUISITION");

        assertThat(result).isEqualTo("PR-" + currentYear + "-0001");
        assertThat(seq.getNextNumber()).isEqualTo(2);
    }

    @Test
    void nextNumber_incrementsCounter_onSecondCall() {
        DocumentSequence seq = sequence("PR", 5, true, currentYear);
        when(repo.findByCompanyIdAndDocType(companyId, "PURCHASE_REQUISITION"))
                .thenReturn(Optional.of(seq));
        when(repo.save(seq)).thenReturn(seq);

        String result = service.nextNumber("PURCHASE_REQUISITION");

        assertThat(result).isEqualTo("PR-" + currentYear + "-0005");
        assertThat(seq.getNextNumber()).isEqualTo(6);
    }

    // ── non-year-reset sequences ──────────────────────────────────────────────────

    @Test
    void nextNumber_formatsWithoutYear_whenYearResetFalse() {
        DocumentSequence seq = sequence("INV", 42, false, null);
        when(repo.findByCompanyIdAndDocType(companyId, "INVOICE"))
                .thenReturn(Optional.of(seq));
        when(repo.save(seq)).thenReturn(seq);

        String result = service.nextNumber("INVOICE");

        assertThat(result).isEqualTo("INV-0042");
        assertThat(seq.getNextNumber()).isEqualTo(43);
    }

    // ── year change resets counter ────────────────────────────────────────────────

    @Test
    void nextNumber_resetsToOne_whenYearChanges() {
        int previousYear = currentYear - 1;
        DocumentSequence seq = sequence("PR", 999, true, previousYear);
        when(repo.findByCompanyIdAndDocType(companyId, "PURCHASE_REQUISITION"))
                .thenReturn(Optional.of(seq));
        when(repo.save(seq)).thenReturn(seq);

        String result = service.nextNumber("PURCHASE_REQUISITION");

        assertThat(result).isEqualTo("PR-" + currentYear + "-0001");
        assertThat(seq.getNextNumber()).isEqualTo(2);
        assertThat(seq.getCurrentYear()).isEqualTo(currentYear);
    }

    // ── missing docType ───────────────────────────────────────────────────────────

    @Test
    void nextNumber_throwsIllegalArgument_whenDocTypeNotConfigured() {
        when(repo.findByCompanyIdAndDocType(companyId, "UNKNOWN"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.nextNumber("UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UNKNOWN");
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    private DocumentSequence sequence(String prefix, int nextNumber,
                                      boolean yearReset, Integer year) {
        DocumentSequence seq = new DocumentSequence();
        seq.setId(UUID.randomUUID());
        seq.setCompanyId(companyId);
        seq.setDocType("PURCHASE_REQUISITION");
        seq.setPrefix(prefix);
        seq.setNextNumber(nextNumber);
        seq.setYearReset(yearReset);
        seq.setCurrentYear(year);
        return seq;
    }
}
