package com.erp.hr.web;

import com.erp.hr.application.EmployeeService;
import com.erp.hr.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/hr/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService service;

    @PostMapping
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createEmployee(request));
    }

    @GetMapping
    public Page<EmployeeDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID projectSiteId,
            Pageable pageable) {
        return service.searchEmployees(search, type, status, projectSiteId, pageable);
    }

    @GetMapping("/{id}")
    public EmployeeDto get(@PathVariable UUID id) {
        return service.getEmployee(id);
    }

    @PutMapping("/{id}")
    public EmployeeDto update(@PathVariable UUID id, @RequestBody UpdateEmployeeRequest request) {
        return service.updateEmployee(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void terminate(@PathVariable UUID id) {
        service.terminateEmployee(id);
    }
}
