package com.erp.platform.application;

import com.erp.platform.domain.AppSetting;
import com.erp.platform.infrastructure.AppSettingRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.AppSettingResponse;
import com.erp.platform.web.dto.UpdateSettingRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppSettingService {

    private final AppSettingRepository repo;
    private final CurrentUser currentUser;

    public String getValue(String key) {
        return repo.findByCompanyIdAndKey(currentUser.getCompanyId(), key)
                .map(AppSetting::getValue)
                .orElseThrow(() -> new IllegalArgumentException("Setting not found: " + key));
    }

    public double getValueAsDouble(String key) {
        return Double.parseDouble(getValue(key));
    }

    public int getValueAsInt(String key) {
        return Integer.parseInt(getValue(key));
    }

    public double getEpfEmployeeRate()         { return getValueAsDouble("epf_employee_rate"); }
    public double getEpfEmployerRate()         { return getValueAsDouble("epf_employer_rate"); }
    public double getEtfRate()                 { return getValueAsDouble("etf_rate"); }
    public double getDirectPurchaseThreshold() { return getValueAsDouble("direct_purchase_threshold"); }
    public double getPettyCashFloatLimit()     { return getValueAsDouble("petty_cash_float_limit"); }

    @HasPermission("platform:manage_settings")
    public List<AppSettingResponse> listAll() {
        return repo.findByCompanyId(currentUser.getCompanyId())
                .stream().map(this::toDto).toList();
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public AppSettingResponse setValue(String key, UpdateSettingRequest request) {
        AppSetting setting = repo.findByCompanyIdAndKey(currentUser.getCompanyId(), key)
                .orElseThrow(() -> new IllegalArgumentException("Setting not found: " + key));
        setting.setValue(request.value());
        return toDto(repo.save(setting));
    }

    private AppSettingResponse toDto(AppSetting s) {
        return new AppSettingResponse(
                s.getId(), s.getCompanyId(), s.getKey(),
                s.getValue(), s.getValueType(), s.getDescription());
    }
}
