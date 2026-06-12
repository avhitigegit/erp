package com.erp;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies that Spring Modulith module boundaries are respected.
 * This test runs on every CI build — boundary violations are build failures.
 */
class ModularityTests {

    ApplicationModules modules = ApplicationModules.of(ErpApplication.class);

    @Test
    void verifiesModularStructure() {
        modules.verify();
    }
}
