package com.smartengineering.backend.studyschedule.service;

import com.smartengineering.backend.studyschedule.dao.StudyScheduleDAO;
import com.smartengineering.backend.studyschedule.model.StudySchedule;
import com.smartengineering.backend.studyschedule.model.StudyScheduleRequest;
import com.smartengineering.backend.studyschedule.model.StudyScheduleStatus;
import com.smartengineering.backend.tracking.ActivityHistoryService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class StudyScheduleService {

    private final StudyScheduleDAO studyScheduleDAO;
    private final ActivityHistoryService activityHistoryService;

    public StudyScheduleService(
            StudyScheduleDAO studyScheduleDAO,
            ActivityHistoryService activityHistoryService) {
        this.studyScheduleDAO = studyScheduleDAO;
        this.activityHistoryService = activityHistoryService;
    }

    public List<StudySchedule> getSchedules(long userId) {
        requireUser(userId);
        return studyScheduleDAO.findAllForUser(userId);
    }

    public List<StudySchedule> getSchedulesForDate(
            long userId,
            LocalDate date) {
        requireUser(userId);
        return studyScheduleDAO.findForDate(userId, date);
    }

    public StudySchedule create(
            long userId,
            StudyScheduleRequest request) {
        requireUser(userId);
        validateTimeRange(request);
        requireNoOverlap(userId, request, 0);
        return studyScheduleDAO.insert(userId, request);
    }

    public StudySchedule update(
            long userId,
            long scheduleId,
            StudyScheduleRequest request) {
        requireUser(userId);
        requirePositiveId(scheduleId, "scheduleId");
        requireSchedule(userId, scheduleId);
        validateTimeRange(request);
        requireNoOverlap(userId, request, scheduleId);
        return studyScheduleDAO.update(userId, scheduleId, request)
                .orElseThrow(this::scheduleNotFound);
    }

    public StudySchedule updateStatus(
            long userId,
            long scheduleId,
            StudyScheduleStatus status) {
        requireUser(userId);
        requirePositiveId(scheduleId, "scheduleId");
        requireSchedule(userId, scheduleId);
        StudySchedule updated = studyScheduleDAO.updateStatus(userId, scheduleId, status)
                .orElseThrow(this::scheduleNotFound);
        if (status == StudyScheduleStatus.COMPLETED) {
            activityHistoryService.recordScheduleCompletion(userId, scheduleId);
        }
        return updated;
    }

    public void delete(long userId, long scheduleId) {
        requireUser(userId);
        requirePositiveId(scheduleId, "scheduleId");
        if (!studyScheduleDAO.delete(userId, scheduleId)) {
            throw scheduleNotFound();
        }
    }

    private void requireUser(long userId) {
        requirePositiveId(userId, "userId");
        if (!studyScheduleDAO.userExists(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User was not found."
            );
        }
    }

    private void requireSchedule(long userId, long scheduleId) {
        if (studyScheduleDAO.findByUserAndId(userId, scheduleId).isEmpty()) {
            throw scheduleNotFound();
        }
    }

    private void validateTimeRange(StudyScheduleRequest request) {
        if (request.startTime() == null || request.endTime() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start time and end time are required."
            );
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End time must be later than start time."
            );
        }
    }

    private void requireNoOverlap(
            long userId,
            StudyScheduleRequest request,
            long excludedScheduleId) {
        if (studyScheduleDAO.hasOverlap(
                userId,
                request.studyDate(),
                request.startTime(),
                request.endTime(),
                excludedScheduleId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This schedule overlaps another study schedule."
            );
        }
    }

    private void requirePositiveId(long id, String parameterName) {
        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    parameterName + " must be a positive number."
            );
        }
    }

    private ResponseStatusException scheduleNotFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Study schedule was not found."
        );
    }
}
