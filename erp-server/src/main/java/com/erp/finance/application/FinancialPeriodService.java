package com.erp.finance.application;

import com.erp.finance.api.FinancialPeriodDto;
import com.erp.finance.domain.FinancialPeriod;
import com.erp.finance.infrastructure.FinancialPeriodRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinancialPeriodService {

    private final FinancialPeriodRepository periodRepository;
    private final PlatformApi platformApi;

    @Transactional
    public FinancialPeriod getOrCreatePeriod(UUID companyId, int year, int month) {
        return periodRepository.findByCompanyIdAndYearAndMonth(companyId, year, month)
                .orElseGet(() -> {
                    FinancialPeriod p = new FinancialPeriod();
                    p.setCompanyId(companyId);
                    p.setYear(year);
                    p.setMonth(month);
                    return periodRepository.save(p);
                });
    }

    @Transactional
    public void validatePeriodOpen(UUID companyId, LocalDate entryDate) {
        FinancialPeriod period = getOrCreatePeriod(
                companyId, entryDate.getYear(), entryDate.getMonthValue());
        if ("locked".equals(period.getStatus())) {
            throw new IllegalStateException(
                    "Financial period " + entryDate.getYear() + "-" +
                    entryDate.getMonthValue() + " is locked");
        }
    }

    @Transactional
    public FinancialPeriodDto getCurrentOpenPeriod(UUID companyId) {
        LocalDate today = LocalDate.now();
        return toDto(getOrCreatePeriod(companyId, today.getYear(), today.getMonthValue()));
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<FinancialPeriodDto> listPeriods() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return periodRepository.findByCompanyIdOrderByYearDescMonthDesc(companyId)
                .stream().map(this::toDto).toList();
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public FinancialPeriodDto lockPeriod(UUID periodId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        FinancialPeriod period = periodRepository.findById(periodId)
                .filter(p -> p.getCompanyId().equals(companyId))
                .orElseThrow(() -> new EntityNotFoundException("Period not found: " + periodId));

        if ("locked".equals(period.getStatus())) {
            throw new IllegalStateException("Period is already locked");
        }

        period.setStatus("locked");
        period.setLockedBy(platformApi.getCurrentUserId());
        period.setLockedAt(Instant.now());
        return toDto(periodRepository.save(period));
    }

    public FinancialPeriodDto toDto(FinancialPeriod p) {
        return new FinancialPeriodDto(p.getId(), p.getCompanyId(), p.getYear(), p.getMonth(), p.getStatus());
    }
}
