package com.smartengineering.desktop.screens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminModuleSupportTest {

    @Test
    void searchIsCaseInsensitiveAcrossSupportedFields() {
        assertTrue(AdminModuleSupport.contains("Data Structures", "structures"));
        assertTrue(AdminModuleSupport.containsAny(
                new String[]{"Java", "Programming", "Backend systems"},
                "BACKEND"
        ));
        assertFalse(AdminModuleSupport.contains("Java", "python"));
    }

    @Test
    void roleAndEmptyFiltersMatchAll() {
        assertTrue(AdminModuleSupport.matchesRole("ADMIN", "ALL"));
        assertTrue(AdminModuleSupport.matchesRole("STUDENT", "student"));
        assertFalse(AdminModuleSupport.matchesRole("STUDENT", "ADMIN"));
        assertTrue(AdminModuleSupport.contains(null, ""));
    }
}
