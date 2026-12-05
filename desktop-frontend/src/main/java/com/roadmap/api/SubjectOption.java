package com.roadmap.api;

public record SubjectOption(int subjectId, String subjectName, String subjectCode) {
    @Override
    public String toString() {
        return subjectName;
    }
}
