package com.roadmap.controller;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;

@RestController
@RequestMapping("/api/study-schedule")
@org.springframework.context.annotation.Profile("roadmap")
public class StudyScheduleController {
    private final StudySchedulerService studySchedulerService;
    private final ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    public StudyScheduleController(StudySchedulerService studySchedulerService,
                                   ObjectProvider<StudentProfileService> studentProfileServiceProvider) {
        this.studySchedulerService = studySchedulerService;
        this.studentProfileServiceProvider = studentProfileServiceProvider;
    }

    @PostMapping("/generate")
    public int generate() {
        return studySchedulerService.generateSchedule();
    }

    @GetMapping("/today")
    public List<StudyTask> today() {
        return studySchedulerService.getTodayTasks(currentStudentProfile().userId());
    }

    @GetMapping("/upcoming")
    public List<StudyTask> upcoming() {
        return studySchedulerService.getUpcomingTasks(currentStudentProfile().userId());
    }

    private StudentProfile currentStudentProfile() {
        StudentProfileService profileService = studentProfileServiceProvider.getIfAvailable();
        if (profileService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Student profile integration is not configured");
        }
        StudentProfile profile = profileService.getStudentProfile();
        if (profile == null || profile.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No authenticated student profile");
        }
        return profile;
    }
}
