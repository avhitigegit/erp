package com.erp.platform.application;

import com.erp.platform.api.PlatformApi;
import com.erp.platform.web.dto.ManagementDashboardDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ManagementDashboardServiceTest {

    @Mock JdbcTemplate jdbc;
    @Mock PlatformApi  platformApi;
    @InjectMocks ManagementDashboardService service;

    private final UUID companyId = UUID.randomUUID();

    @BeforeEach
    void setup() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);

        // Default stubs — all queries return 0 / BigDecimal.ZERO
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(0L);
        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class))).thenReturn(BigDecimal.ZERO);
        when(jdbc.queryForObject(anyString(), eq(Long.class), any())).thenReturn(0L);
        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), any())).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void getDashboard_returnsAllFourKpiBlocks() {
        ManagementDashboardDto dto = service.getDashboard();

        assertThat(dto).isNotNull();
        assertThat(dto.procurement()).isNotNull();
        assertThat(dto.inventory()).isNotNull();
        assertThat(dto.finance()).isNotNull();
        assertThat(dto.hr()).isNotNull();
    }

    @Test
    void getDashboard_openRequisitionsReflectCount() {
        when(jdbc.queryForObject(
                contains("purchase_requisition"), eq(Long.class), eq(companyId)))
                .thenReturn(7L);

        ManagementDashboardDto dto = service.getDashboard();

        assertThat(dto.procurement().openRequisitions()).isEqualTo(7L);
    }

    @Test
    void getDashboard_nullFromJdbcDefaultsToZero() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(null);
        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class))).thenReturn(null);

        ManagementDashboardDto dto = service.getDashboard();

        assertThat(dto.finance().totalPayables()).isEqualTo(BigDecimal.ZERO);
        assertThat(dto.hr().activeEmployees()).isEqualTo(0L);
    }

    @Test
    void getDashboard_usesCurrentCompanyId() {
        service.getDashboard();
        verify(platformApi).getCurrentCompanyId();
    }
}
