package com.erp.platform.application;

import com.erp.platform.domain.AppSetting;
import com.erp.platform.infrastructure.AppSettingRepository;
import com.erp.platform.web.dto.UpdateSettingRequest;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppSettingServiceTest {

    @Mock AppSettingRepository repo;
    @Mock CurrentUser currentUser;

    @InjectMocks AppSettingService service;

    private final UUID companyId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(currentUser.getCompanyId()).thenReturn(companyId);
    }

    // ── getValue ────────────────────────────────────────────────────────────────

    @Test
    void getValue_returnsValue_whenSettingExists() {
        when(repo.findByCompanyIdAndKey(companyId, "epf_employee_rate"))
                .thenReturn(Optional.of(setting("epf_employee_rate", "0.08")));

        assertThat(service.getValue("epf_employee_rate")).isEqualTo("0.08");
    }

    @Test
    void getValue_throwsIllegalArgument_whenSettingNotFound() {
        when(repo.findByCompanyIdAndKey(companyId, "missing_key")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getValue("missing_key"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing_key");
    }

    // ── getValueAsDouble ─────────────────────────────────────────────────────────

    @Test
    void getValueAsDouble_parsesString() {
        when(repo.findByCompanyIdAndKey(companyId, "etf_rate"))
                .thenReturn(Optional.of(setting("etf_rate", "0.03")));

        assertThat(service.getValueAsDouble("etf_rate")).isEqualTo(0.03);
    }

    @Test
    void getEpfEmployeeRate_returnsDouble() {
        when(repo.findByCompanyIdAndKey(companyId, "epf_employee_rate"))
                .thenReturn(Optional.of(setting("epf_employee_rate", "0.08")));

        assertThat(service.getEpfEmployeeRate()).isEqualTo(0.08);
    }

    @Test
    void getDirectPurchaseThreshold_returnsDouble() {
        when(repo.findByCompanyIdAndKey(companyId, "direct_purchase_threshold"))
                .thenReturn(Optional.of(setting("direct_purchase_threshold", "25000")));

        assertThat(service.getDirectPurchaseThreshold()).isEqualTo(25000.0);
    }

    // ── listAll ──────────────────────────────────────────────────────────────────

    @Test
    void listAll_returnsMappedDtos() {
        when(repo.findByCompanyId(companyId)).thenReturn(List.of(
                setting("k1", "v1"), setting("k2", "v2")));

        var result = service.listAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting("key").containsExactly("k1", "k2");
        assertThat(result).extracting("value").containsExactly("v1", "v2");
    }

    // ── setValue ─────────────────────────────────────────────────────────────────

    @Test
    void setValue_updatesValueAndReturnsSavedDto() {
        AppSetting existing = setting("etf_rate", "0.03");
        when(repo.findByCompanyIdAndKey(companyId, "etf_rate")).thenReturn(Optional.of(existing));
        when(repo.save(existing)).thenReturn(existing);

        var result = service.setValue("etf_rate", new UpdateSettingRequest("0.04"));

        assertThat(result.value()).isEqualTo("0.04");
        assertThat(existing.getValue()).isEqualTo("0.04");
        verify(repo).save(existing);
    }

    @Test
    void setValue_throwsIllegalArgument_whenKeyNotFound() {
        when(repo.findByCompanyIdAndKey(companyId, "unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setValue("unknown", new UpdateSettingRequest("x")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private AppSetting setting(String key, String value) {
        AppSetting s = new AppSetting();
        s.setId(UUID.randomUUID());
        s.setCompanyId(companyId);
        s.setKey(key);
        s.setValue(value);
        s.setValueType("decimal");
        return s;
    }
}
