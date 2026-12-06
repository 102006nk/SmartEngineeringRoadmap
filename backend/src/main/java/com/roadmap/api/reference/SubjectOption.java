package com.roadmap.api.reference;

import java.math.BigDecimal;

public record SubjectOption(
        int subjectId,
        int branchId,
        int semesterId,
        String subjectCode,
        String subjectName,
        BigDecimal credits,
        String description) {
}
