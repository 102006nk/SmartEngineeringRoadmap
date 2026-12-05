package com.roadmap.integration;

import java.math.BigDecimal;
import java.util.List;

import com.roadmap.model.Subject;

public interface StudentProfileService {
    StudentProfile getStudentProfile();
    BigDecimal getDailyStudyHours();
    List<Subject> getStudentSubjects();
}
