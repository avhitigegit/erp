package com.erp.finance.infrastructure;

import com.erp.finance.domain.PettyCashVoucher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PettyCashVoucherRepository extends JpaRepository<PettyCashVoucher, UUID> {

    List<PettyCashVoucher> findByFloatIdOrderByCreatedAtDesc(UUID floatId);

    List<PettyCashVoucher> findByFloatIdAndStatusOrderByCreatedAtDesc(UUID floatId, String status);

    Optional<PettyCashVoucher> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<PettyCashVoucher> findByApprovalInstanceId(UUID approvalInstanceId);
}
