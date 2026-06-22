package com.erp.hr.application;

import com.erp.hr.domain.Employee;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PlatformApi         platformApi;

    @HasPermission("hr:manage_employees")
    @Transactional
    public EmployeeDto createEmployee(CreateEmployeeRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        String empNumber = platformApi.nextDocumentNumber("EMPLOYEE");

        Employee e = new Employee();
        e.setCompanyId(companyId);
        e.setEmpNumber(empNumber);
        e.setFirstName(request.firstName());
        e.setLastName(request.lastName());
        e.setNicNumber(request.nicNumber());
        e.setType(request.type());
        e.setDesignation(request.designation());
        e.setDepartment(request.department());
        e.setProjectSiteId(request.projectSiteId());
        e.setJoinDate(request.joinDate());
        e.setEndDate(request.endDate());
        e.setBankName(request.bankName());
        e.setBranch(request.branch());
        e.setAccountNumber(request.accountNumber());
        e.setBasicSalary(request.basicSalary());
        e.setDailyRate(request.dailyRate());
        e.setEpfNumber(request.epfNumber());
        e.setPhone(request.phone());
        e.setEmail(request.email());
        e.setEmergencyContactName(request.emergencyContactName());
        e.setEmergencyContactPhone(request.emergencyContactPhone());
        e.setCreatedBy(userId);

        Employee saved = employeeRepository.save(e);
        log.info("Employee created: {} {}", saved.getEmpNumber(), saved.getFirstName());
        return toDto(saved);
    }

    @HasPermission("hr:manage_employees")
    @Transactional(readOnly = true)
    public Page<EmployeeDto> searchEmployees(String search, String type, String status,
                                              UUID projectSiteId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return employeeRepository.search(companyId, type, status, projectSiteId, search, pageable)
                .map(this::toDto);
    }

    @HasPermission("hr:manage_employees")
    @Transactional(readOnly = true)
    public EmployeeDto getEmployee(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, id)
                .map(this::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
    }

    @HasPermission("hr:manage_employees")
    @Transactional
    public EmployeeDto updateEmployee(UUID id, UpdateEmployeeRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        Employee e = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));

        if (request.firstName() != null)              e.setFirstName(request.firstName());
        if (request.lastName() != null)               e.setLastName(request.lastName());
        if (request.nicNumber() != null)              e.setNicNumber(request.nicNumber());
        if (request.type() != null)                   e.setType(request.type());
        if (request.designation() != null)            e.setDesignation(request.designation());
        if (request.department() != null)             e.setDepartment(request.department());
        if (request.projectSiteId() != null)          e.setProjectSiteId(request.projectSiteId());
        if (request.endDate() != null)                e.setEndDate(request.endDate());
        if (request.bankName() != null)               e.setBankName(request.bankName());
        if (request.branch() != null)                 e.setBranch(request.branch());
        if (request.accountNumber() != null)          e.setAccountNumber(request.accountNumber());
        if (request.basicSalary() != null)            e.setBasicSalary(request.basicSalary());
        if (request.dailyRate() != null)              e.setDailyRate(request.dailyRate());
        if (request.epfNumber() != null)              e.setEpfNumber(request.epfNumber());
        if (request.phone() != null)                  e.setPhone(request.phone());
        if (request.email() != null)                  e.setEmail(request.email());
        if (request.emergencyContactName() != null)   e.setEmergencyContactName(request.emergencyContactName());
        if (request.emergencyContactPhone() != null)  e.setEmergencyContactPhone(request.emergencyContactPhone());
        if (request.status() != null)                 e.setStatus(request.status());
        e.setUpdatedBy(userId);
        e.setUpdatedAt(Instant.now());

        return toDto(employeeRepository.save(e));
    }

    @HasPermission("hr:manage_employees")
    @Transactional
    public void terminateEmployee(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Employee e = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        e.setStatus("terminated");
        e.setDeleted(true);
        e.setUpdatedAt(Instant.now());
        e.setUpdatedBy(platformApi.getCurrentUserId());
        employeeRepository.save(e);
        log.info("Employee terminated: {}", e.getEmpNumber());
    }

    EmployeeDto toDto(Employee e) {
        return new EmployeeDto(
                e.getId(), e.getCompanyId(), e.getEmpNumber(),
                e.getFirstName(), e.getLastName(),
                e.getFirstName() + " " + e.getLastName(),
                e.getNicNumber(), e.getType(), e.getDesignation(), e.getDepartment(),
                e.getProjectSiteId(), e.getJoinDate(), e.getEndDate(),
                e.getBankName(), e.getBranch(), e.getAccountNumber(),
                e.getBasicSalary(), e.getDailyRate(), e.getEpfNumber(),
                e.getPhone(), e.getEmail(),
                e.getEmergencyContactName(), e.getEmergencyContactPhone(),
                e.getStatus(), e.getCreatedAt());
    }
}
