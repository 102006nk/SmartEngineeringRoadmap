package com.smartengineering.roadmap.api;

import java.math.BigDecimal;

public record StudentProfileDto(
        int profileId,
        int userId,
        int branchId,
        int semesterId,
        String interests,
        String existingSkills,
        String careerGoal,
        BigDecimal dailyStudyHours) {
}
