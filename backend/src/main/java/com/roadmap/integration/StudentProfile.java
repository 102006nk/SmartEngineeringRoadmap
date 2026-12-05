package com.roadmap.integration;

import java.math.BigDecimal;

public record StudentProfile(
        int userId, Integer branchId, Integer semesterId, BigDecimal dailyStudyHours) {
}
