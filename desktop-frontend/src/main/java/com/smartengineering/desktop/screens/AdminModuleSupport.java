package com.smartengineering.desktop.screens;

import java.util.Locale;

public final class AdminModuleSupport {
    private AdminModuleSupport() {}

    public static boolean contains(String value, String query) {
        if (query == null || query.isBlank()) return true;
        if (value == null) return false;
        return value.toLowerCase(Locale.ROOT)
                .contains(query.toLowerCase(Locale.ROOT).trim());
    }

    public static boolean matchesRole(String role, String selectedRole) {
        if (selectedRole == null
                || selectedRole.isBlank()
                || "ALL".equalsIgnoreCase(selectedRole)) {
            return true;
        }
        return selectedRole.equalsIgnoreCase(role);
    }

    public static boolean containsAny(String[] values, String query) {
        if (query == null || query.isBlank()) return true;
        for (String value : values) {
            if (contains(value, query)) return true;
        }
        return false;
    }
}
