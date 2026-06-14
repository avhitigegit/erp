package com.erp.procurement;

import java.util.UUID;

public record RequisitionApprovedEvent(
        UUID requisitionId,
        String prNumber,
        UUID companyId
) {}
