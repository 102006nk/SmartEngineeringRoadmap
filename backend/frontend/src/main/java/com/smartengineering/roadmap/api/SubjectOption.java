package com.smartengineering.roadmap.api;

public record SubjectOption(
        int subjectId,
        int branchId,
        int semesterId,
        String subjectCode,
        String subjectName,
        java.math.BigDecimal credits,
        String description) {
    @Override
    public String toString() {
        return subjectName;
    }
}
