package com.erp.hr.application;

import com.erp.hr.domain.Employee;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.web.dto.CreateEmployeeRequest;
import com.erp.hr.web.dto.EmployeeDto;
import com.erp.hr.web.dto.UpdateEmployeeRequest;
import com.erp.platform.api.PlatformApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceTest {

    @Mock EmployeeRepository employeeRepository;
    @Mock PlatformApi        platformApi;

    @InjectMocks EmployeeService service;

    private final UUID companyId = UUID.randomUUID();
    private final UUID userId    = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
        when(platformApi.getCurrentUserId()).thenReturn(userId);
        when(platformApi.nextDocumentNumber("EMPLOYEE")).thenReturn("EMP-2026-0001");
    }

    @Test
    void createEmployee_setsEmpNumberAndCompanyId() {
        var req = new CreateEmployeeRequest(
                "Kamal", "Perera", "901234567V", "permanent",
                "Engineer", "IT", null, LocalDate.of(2026, 1, 1),
                null, null, null, null, new BigDecimal("85000"), null,
                "EPF001", "0771234567", "kamal@erp.lk",
                "Nimal Perera", "0761234567");

        Employee saved = employeeStub("EMP-2026-0001", "Kamal", "Perera");
        when(employeeRepository.save(any(Employee.class))).thenReturn(saved);

        EmployeeDto dto = service.createEmployee(req);

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee captured = captor.getValue();

        assertThat(captured.getCompanyId()).isEqualTo(companyId);
        assertThat(captured.getEmpNumber()).isEqualTo("EMP-2026-0001");
        assertThat(captured.getFirstName()).isEqualTo("Kamal");
        assertThat(captured.getType()).isEqualTo("permanent");
        assertThat(captured.getBasicSalary()).isEqualByComparingTo("85000");
        assertThat(captured.getCreatedBy()).isEqualTo(userId);

        assertThat(dto.empNumber()).isEqualTo("EMP-2026-0001");
        assertThat(dto.fullName()).isEqualTo("Kamal Perera");
    }

    @Test
    void createEmployee_casual_setsType() {
        var req = new CreateEmployeeRequest(
                "Sunil", "Fernando", null, "casual_daily",
                null, null, null, LocalDate.now(),
                null, null, null, null, null, new BigDecimal("2500"), null,
                null, null, null, null);

        Employee saved = employeeStub("EMP-2026-0002", "Sunil", "Fernando");
        saved.setType("casual_daily");
        saved.setDailyRate(new BigDecimal("2500"));
        when(employeeRepository.save(any(Employee.class))).thenReturn(saved);

        EmployeeDto dto = service.createEmployee(req);

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("casual_daily");
        assertThat(captor.getValue().getDailyRate()).isEqualByComparingTo("2500");
    }

    @Test
    void updateEmployee_onlyChangesProvidedFields() {
        Employee existing = employeeStub("EMP-2026-0001", "Kamal", "Perera");
        existing.setBasicSalary(new BigDecimal("85000"));
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(eq(companyId), any()))
                .thenReturn(Optional.of(existing));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UUID empId = existing.getId();
        var update = new UpdateEmployeeRequest(
                null, null, null, null, "Senior Engineer", null,
                null, null, null, null, null,
                new BigDecimal("95000"), null, null, null, null, null, null, null);

        EmployeeDto dto = service.updateEmployee(empId, update);

        assertThat(dto.designation()).isEqualTo("Senior Engineer");
        assertThat(dto.basicSalary()).isEqualByComparingTo("95000");
        assertThat(dto.firstName()).isEqualTo("Kamal"); // unchanged
    }

    @Test
    void terminateEmployee_softDeletes() {
        Employee existing = employeeStub("EMP-2026-0001", "Kamal", "Perera");
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(eq(companyId), any()))
                .thenReturn(Optional.of(existing));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.terminateEmployee(existing.getId());

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertThat(captor.getValue().isDeleted()).isTrue();
        assertThat(captor.getValue().getStatus()).isEqualTo("terminated");
    }

    @Test
    void getEmployee_notFound_throws() {
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(any(), any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getEmployee(UUID.randomUUID()))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Employee employeeStub(String empNumber, String first, String last) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setCompanyId(companyId);
        e.setEmpNumber(empNumber);
        e.setFirstName(first);
        e.setLastName(last);
        e.setType("permanent");
        e.setJoinDate(LocalDate.now());
        e.setStatus("active");
        return e;
    }
}
