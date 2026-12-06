package com.smartengineering.backend.studyschedule.controller;

import com.smartengineering.backend.auth.AuthenticatedUser;
import com.smartengineering.backend.studyschedule.model.StudySchedule;
import com.smartengineering.backend.studyschedule.model.StudyScheduleRequest;
import com.smartengineering.backend.studyschedule.model.StudyScheduleStatusUpdateRequest;
import com.smartengineering.backend.studyschedule.service.StudyScheduleService;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/study-schedules")
@org.springframework.context.annotation.Profile("!roadmap")
public class StudyScheduleController {

    private final StudyScheduleService studyScheduleService;

    public StudyScheduleController(StudyScheduleService studyScheduleService) {
        this.studyScheduleService = studyScheduleService;
    }

    @GetMapping("/user/{userId}")
    public List<StudySchedule> getSchedules(
            @PathVariable @Positive long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return studyScheduleService.getSchedules(
                requireCurrentUser(userId, currentUser)
        );
    }

    @GetMapping("/user/{userId}/date/{date}")
    public List<StudySchedule> getSchedulesForDate(
            @PathVariable @Positive long userId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return studyScheduleService.getSchedulesForDate(
                requireCurrentUser(userId, currentUser),
                date
        );
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<StudySchedule> create(
            @PathVariable @Positive long userId,
            @Valid @RequestBody StudyScheduleRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        StudySchedule created = studyScheduleService.create(
                requireCurrentUser(userId, currentUser),
                request
        );
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{scheduleId}")
                .buildAndExpand(created.scheduleId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/user/{userId}/{scheduleId}")
    public StudySchedule update(
            @PathVariable @Positive long userId,
            @PathVariable @Positive long scheduleId,
            @Valid @RequestBody StudyScheduleRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return studyScheduleService.update(
                requireCurrentUser(userId, currentUser),
                scheduleId,
                request
        );
    }

    @PatchMapping("/user/{userId}/{scheduleId}/status")
    public StudySchedule updateStatus(
            @PathVariable @Positive long userId,
            @PathVariable @Positive long scheduleId,
            @Valid @RequestBody StudyScheduleStatusUpdateRequest request,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return studyScheduleService.updateStatus(
                requireCurrentUser(userId, currentUser),
                scheduleId,
                request.status()
        );
    }

    @DeleteMapping("/user/{userId}/{scheduleId}")
    public ResponseEntity<Void> delete(
            @PathVariable @Positive long userId,
            @PathVariable @Positive long scheduleId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        studyScheduleService.delete(
                requireCurrentUser(userId, currentUser),
                scheduleId
        );
        return ResponseEntity.noContent().build();
    }

    private long requireCurrentUser(
            long requestedUserId,
            AuthenticatedUser currentUser) {
        if (requestedUserId != currentUser.userId()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Study schedule was not found."
            );
        }
        return currentUser.userId();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleInvalidPathIdentifier(
            ConstraintViolationException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "User and schedule IDs must be positive numbers."
        );
        return ResponseEntity.badRequest().body(problem);
    }
}
