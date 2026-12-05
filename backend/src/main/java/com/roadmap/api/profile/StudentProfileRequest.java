package com.roadmap.api.profile;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StudentProfileRequest(
        @NotNull @Positive Integer branchId,
        @NotNull @Positive Integer semesterId,
        String interests,
        String existingSkills,
        String careerGoal,
        @NotNull @DecimalMin("0.25") @DecimalMax("24.00") BigDecimal dailyStudyHours) {
}
