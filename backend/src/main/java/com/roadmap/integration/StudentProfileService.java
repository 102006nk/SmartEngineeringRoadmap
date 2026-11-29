package com.roadmap.integration;

import java.util.List;

import com.roadmap.model.Subject;

public interface StudentProfileService {
    StudentProfile getStudentProfile();
    int getDailyStudyHours();
    List<Subject> getStudentSubjects();
}
