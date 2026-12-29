package com.roadmap.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.dao.StudyTaskDAO;
import com.roadmap.dao.SubjectDAO;
import com.roadmap.integration.RoadmapItem;
import com.roadmap.integration.RoadmapService;
import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.model.StudyTask;
import com.roadmap.model.Subject;
import com.smartengineering.backend.tracking.ActivityHistoryService;
import com.smartengineering.backend.tracking.SkillTrackingService;

@Service
public class StudySchedulerService {
    private static final LocalTime STUDY_DAY_START = LocalTime.of(9, 0);
    private static final LocalTime STUDY_DAY_END = LocalTime.of(22, 0);
    private static final int MAX_SESSION_MINUTES = 45;
    private static final int BREAK_MINUTES = 15;

    private final StudyTaskDAO studyTaskDAO;
    private final SubjectDAO subjectDAO;
    private final ObjectProvider<StudentProfileService> studentProfileServiceProvider;
    private final ObjectProvider<RoadmapService> roadmapServiceProvider;
    private final ActivityHistoryService activityHistoryService;
    private final SkillTrackingService skillTrackingService;

    @Autowired
    public StudySchedulerService(
            StudyTaskDAO studyTaskDAO,
            SubjectDAO subjectDAO,
            ObjectProvider<StudentProfileService> studentProfileServiceProvider,
            ObjectProvider<RoadmapService> roadmapServiceProvider,
            ActivityHistoryService activityHistoryService,
            SkillTrackingService skillTrackingService) {
        this.studyTaskDAO = studyTaskDAO;
        this.subjectDAO = subjectDAO;
        this.studentProfileServiceProvider = studentProfileServiceProvider;
        this.roadmapServiceProvider = roadmapServiceProvider;
        this.activityHistoryService = activityHistoryService;
        this.skillTrackingService = skillTrackingService;
    }

    public StudySchedulerService(
            StudyTaskDAO studyTaskDAO,
            SubjectDAO subjectDAO,
            ObjectProvider<StudentProfileService> studentProfileServiceProvider,
            ObjectProvider<RoadmapService> roadmapServiceProvider) {
        this(studyTaskDAO, subjectDAO, studentProfileServiceProvider,
                roadmapServiceProvider, null, null);
    }

    @Transactional
    public int generateSchedule() {
        StudentProfileService profileService = studentProfileServiceProvider.getIfAvailable();
        if (profileService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "StudentProfileService integration is not configured");
        }
        StudentProfile profile = profileService.getStudentProfile();
        if (profile == null || profile.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Complete your student profile before generating study tasks");
        }
        if (profile.branchId() == null || profile.semesterId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student branch and semester must be configured");
        }
        BigDecimal dailyStudyHours = profileService.getDailyStudyHours();
        if (dailyStudyHours == null
                || dailyStudyHours.compareTo(BigDecimal.ZERO) <= 0
                || dailyStudyHours.compareTo(BigDecimal.valueOf(24)) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student daily study hours must be greater than 0 and no more than 24");
        }
        int dailyMinutesLimit = dailyStudyHours.multiply(BigDecimal.valueOf(60))
                .setScale(0, RoundingMode.FLOOR)
                .intValueExact();
        if (dailyMinutesLimit <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student daily study hours are too small to schedule a task");
        }

        RoadmapService roadmapService = roadmapServiceProvider.getIfAvailable();
        if (roadmapService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "RoadmapService integration is not configured");
        }
        Integer roadmapId = roadmapService.getActiveRoadmap();
        if (roadmapId == null || roadmapId <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The student does not have an active roadmap");
        }
        if (!studyTaskDAO.lockRoadmapForSchedule(profile.userId(), roadmapId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The active roadmap does not belong to the current student");
        }
        List<RoadmapItem> pendingItems = roadmapService.getPendingRoadmapItems();
        if (pendingItems == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "RoadmapService returned a null pending-item list");
        }
        if (pendingItems.isEmpty()) {
            return 0;
        }

        List<Subject> subjects = subjectDAO.findByBranchAndSemester(
                profile.branchId(), profile.semesterId());
        if (subjects.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No subjects are configured for your profile branch and semester. "
                            + "Add subjects to branch_semester_subjects before scheduling.");
        }
        Map<Integer, Subject> subjectsById = new HashMap<>();
        for (Subject subject : subjects) {
            subjectsById.put(subject.getSubjectId(), subject);
        }
        validatePendingItems(pendingItems, subjectsById);

        List<StudyTask> existingTasks = studyTaskDAO.findByUserIdForSchedule(profile.userId());
        ScheduleState scheduleState = new ScheduleState(existingTasks, LocalDate.now());
        return createTasks(profile.userId(), roadmapId, dailyMinutesLimit, pendingItems, scheduleState);
    }

    public List<StudyTask> getTasksByUserId(int userId) {
        return studyTaskDAO.findByUserId(userId);
    }

    public List<StudyTask> getTodayTasks(int userId) {
        return studyTaskDAO.findTodayByUserId(userId);
    }

    public List<StudyTask> getUpcomingTasks(int userId) {
        return studyTaskDAO.findUpcomingByUserId(userId);
    }

    @Transactional
    public void updateTaskStatus(int taskId, int userId, String status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task status is required");
        }
        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED").contains(normalizedStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid study task status: " + status);
        }
        StudyTask task = studyTaskDAO.findByIdForUpdate(taskId, userId);
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found for user");
        }
        if ("COMPLETED".equalsIgnoreCase(task.getStatus())
                && !"COMPLETED".equals(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A completed study task cannot be reopened");
        }
        if (!studyTaskDAO.updateStatus(taskId, userId, normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found for user");
        }
        Integer roadmapItemId = studyTaskDAO.findRoadmapItemId(taskId, userId);
        if (roadmapItemId != null) {
            studyTaskDAO.synchronizeRoadmapItemStatus(roadmapItemId, userId);
        }
        if ("COMPLETED".equals(normalizedStatus) && activityHistoryService != null) {
            activityHistoryService.recordTaskCompletion(userId, taskId);
            Integer skillId = studyTaskDAO.findSkillIdForRoadmapItem(roadmapItemId);
            skillTrackingService.trackDirectSkill(userId, skillId);
            skillTrackingService.trackSubjectSkills(userId, task.getSubjectId());
        }
    }

    @Transactional
    public void reschedulePendingTask(
            int taskId, int userId, LocalDate scheduledDate, LocalTime startTime) {
        if (scheduledDate == null || startTime == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A scheduled date and start time are required");
        }
        if (scheduledDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A task cannot be rescheduled into the past");
        }

        Integer roadmapId = studyTaskDAO.findRoadmapIdForUser(taskId, userId);
        if (roadmapId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found for user");
        }
        if (!studyTaskDAO.lockRoadmapForSchedule(userId, roadmapId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The task roadmap does not belong to the current student");
        }
        StudyTask task = studyTaskDAO.findByIdForUpdate(taskId, userId);
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found for user");
        }
        if (!"PENDING".equalsIgnoreCase(task.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only pending study tasks can be rescheduled");
        }
        Integer estimatedMinutes = task.getEstimatedMinutes();
        if (estimatedMinutes == null || estimatedMinutes <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The task has no valid estimated duration");
        }

        StudentProfileService profileService = studentProfileServiceProvider.getIfAvailable();
        if (profileService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "StudentProfileService integration is not configured");
        }
        StudentProfile profile = profileService.getStudentProfile();
        if (profile == null || profile.userId() != userId) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "No authenticated student profile is available");
        }
        BigDecimal dailyStudyHours = profileService.getDailyStudyHours();
        if (dailyStudyHours == null
                || dailyStudyHours.compareTo(BigDecimal.ZERO) <= 0
                || dailyStudyHours.compareTo(BigDecimal.valueOf(24)) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student daily study hours must be greater than 0 and no more than 24");
        }
        int dailyMinutesLimit = dailyStudyHours.multiply(BigDecimal.valueOf(60))
                .setScale(0, RoundingMode.FLOOR)
                .intValueExact();

        if (startTime.isBefore(STUDY_DAY_START) || !startTime.isBefore(STUDY_DAY_END)
                || estimatedMinutes > dailyMinutesLimit
                || (scheduledDate.equals(LocalDate.now())
                        && !startTime.isAfter(LocalTime.now()))
                || estimatedMinutes > Duration.between(startTime, STUDY_DAY_END).toMinutes()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The rescheduled task must fit within the selected day's time window and daily limit");
        }
        LocalTime endTime = startTime.plusMinutes(estimatedMinutes);

        long scheduledMinutes = 0;
        List<StudyTask> scheduledTasks = studyTaskDAO.findScheduledTasksForDateForUpdate(
                userId, scheduledDate, taskId);
        for (StudyTask scheduledTask : scheduledTasks) {
            if (scheduledTask.getStartTime() == null || scheduledTask.getEndTime() == null
                    || !scheduledTask.getEndTime().isAfter(scheduledTask.getStartTime())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Another task on that date has an invalid time slot");
            }
            if (startTime.isBefore(scheduledTask.getEndTime())
                    && endTime.isAfter(scheduledTask.getStartTime())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The selected time conflicts with another scheduled task");
            }
            int slotMinutes = Math.toIntExact(Duration.between(
                    scheduledTask.getStartTime(), scheduledTask.getEndTime()).toMinutes());
            Integer existingEstimate = scheduledTask.getEstimatedMinutes();
            scheduledMinutes += existingEstimate == null
                    ? slotMinutes : Math.max(slotMinutes, existingEstimate);
        }
        if (scheduledMinutes + estimatedMinutes > dailyMinutesLimit) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Rescheduling would exceed your daily study-hours limit");
        }
        if (!studyTaskDAO.updateSchedule(
                taskId, userId, scheduledDate, startTime, endTime)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The pending task changed while it was being rescheduled");
        }
    }

    public int getCompletedTasksCount(int userId) {
        return studyTaskDAO.countByStatus(userId, "COMPLETED");
    }

    public int getPendingTasksCount(int userId) {
        return studyTaskDAO.countByStatus(userId, "PENDING");
    }

    private void validatePendingItems(List<RoadmapItem> pendingItems, Map<Integer, Subject> subjectsById) {
        for (RoadmapItem item : pendingItems) {
            if (item == null || item.title() == null || item.title().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "RoadmapService returned a pending item without a title");
            }
            if (item.subjectId() == null || !subjectsById.containsKey(item.subjectId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Schedule generation requires a roadmap-item-to-subject mapping");
            }
            if (item.estimatedMinutes() <= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Schedule generation requires an estimated duration for each roadmap item");
            }
        }
    }

    private int createTasks(int userId, int roadmapId, int dailyMinutesLimit,
                            List<RoadmapItem> pendingItems, ScheduleState scheduleState) {
        LocalDate scheduledDate = LocalDate.now();
        LocalTime nextStart = STUDY_DAY_START;
        int created = 0;

        int itemIndex = 0;
        for (RoadmapItem item : pendingItems) {
            int remainingMinutes = item.estimatedMinutes();
            int sessionNumber = 1;
            while (remainingMinutes > 0) {
                int sessionMinutes = Math.min(
                        Math.min(MAX_SESSION_MINUTES, dailyMinutesLimit), remainingMinutes);
                String title = sessionTitle(item.title(), sessionNumber);

                if (studyTaskDAO.existsDuplicate(
                        userId, roadmapId, title, item.subjectId(), item.description())) {
                    StudyTask existing = scheduleState.findTask(
                            roadmapId, title, item.subjectId(), item.description());
                    if (existing != null
                            && !"COMPLETED".equalsIgnoreCase(existing.getStatus())
                            && existing.getScheduledDate() != null
                            && !existing.getScheduledDate().isBefore(scheduledDate)) {
                        scheduledDate = existing.getScheduledDate();
                        if (existing.getEndTime() != null) {
                            LocalTime afterExisting = existing.getEndTime().plusMinutes(BREAK_MINUTES);
                            if (scheduledDate.isAfter(LocalDate.now()) || afterExisting.isAfter(nextStart)) {
                                nextStart = afterExisting;
                            }
                        } else {
                            nextStart = STUDY_DAY_END;
                        }
                    }
                    remainingMinutes -= sessionMinutes;
                    sessionNumber++;
                    continue;
                }

                LocalTime sessionStart = scheduleState.findAvailableStart(
                        scheduledDate, nextStart, sessionMinutes, dailyMinutesLimit);
                if (sessionStart == null) {
                    scheduledDate = scheduledDate.plusDays(1);
                    nextStart = STUDY_DAY_START;
                    continue;
                }
                LocalTime sessionEnd = sessionStart.plusMinutes(sessionMinutes);

                StudyTask task = new StudyTask();
                task.setUserId(userId);
                task.setRoadmapId(roadmapId);
                task.setRoadmapItemId(item.itemId());
                task.setSubjectId(item.subjectId());
                task.setTaskTitle(title);
                task.setDescription(item.description());
                task.setScheduledDate(scheduledDate);
                task.setStartTime(sessionStart);
                task.setEndTime(sessionEnd);
                task.setEstimatedMinutes(sessionMinutes);
                task.setPriority(sequencePriority(itemIndex, pendingItems.size()));
                task.setStatus("PENDING");

                studyTaskDAO.insert(task);
                scheduleState.addTask(task);
                created++;
                remainingMinutes -= sessionMinutes;
                sessionNumber++;
                nextStart = sessionEnd.plusMinutes(BREAK_MINUTES);
            }
            itemIndex++;
        }
        return created;
    }

    private String sequencePriority(int itemIndex, int itemCount) {
        int highPriorityCount = (itemCount + 2) / 3;
        int mediumPriorityEnd = (itemCount * 2 + 2) / 3;
        if (itemIndex < highPriorityCount) {
            return "HIGH";
        }
        return itemIndex < mediumPriorityEnd ? "MEDIUM" : "LOW";
    }

    private String sessionTitle(String title, int sessionNumber) {
        if (sessionNumber == 1) {
            return title;
        }
        String suffix = sessionNumber == 2 ? " (continued)" : " (continued " + sessionNumber + ")";
        int titleLength = Math.min(title.length(), 150 - suffix.length());
        return title.substring(0, titleLength).stripTrailing() + suffix;
    }

    private record TimeSlot(LocalTime start, LocalTime end) {}

    private static final class ScheduleState {
        private final Map<LocalDate, Integer> minutesByDate = new HashMap<>();
        private final Map<LocalDate, List<TimeSlot>> slotsByDate = new HashMap<>();
        private final Set<LocalDate> unavailableDates = new HashSet<>();
        private final List<StudyTask> tasks;
        private final LocalDate today;

        private ScheduleState(List<StudyTask> tasks, LocalDate today) {
            this.tasks = new ArrayList<>(tasks);
            this.today = today;
            for (StudyTask task : tasks) {
                addToScheduleState(task);
            }
        }

        private LocalTime findAvailableStart(LocalDate date, LocalTime earliestStart,
                                             int sessionMinutes, int dailyMinutesLimit) {
            if (unavailableDates.contains(date)
                    || dailyMinutesLimit - minutesByDate.getOrDefault(date, 0) < sessionMinutes) {
                return null;
            }
            List<TimeSlot> occupiedSlots = slotsByDate.getOrDefault(date, List.of()).stream()
                    .sorted(Comparator.comparing(TimeSlot::start))
                    .toList();
            LocalTime candidate = earliestStart;
            while (!candidate.plusMinutes(sessionMinutes).isAfter(STUDY_DAY_END)) {
                boolean movedPastConflict = false;
                for (TimeSlot slot : occupiedSlots) {
                    if (candidate.isBefore(slot.end())
                            && candidate.plusMinutes(sessionMinutes).isAfter(slot.start())) {
                        candidate = slot.end().plusMinutes(BREAK_MINUTES);
                        movedPastConflict = true;
                        break;
                    }
                }
                if (!movedPastConflict) {
                    return candidate;
                }
            }
            return null;
        }

        private StudyTask findTask(int roadmapId, String title, Integer subjectId, String description) {
            return tasks.stream()
                    .filter(task -> roadmapId == task.getRoadmapId()
                            && title.equals(task.getTaskTitle())
                            && java.util.Objects.equals(subjectId, task.getSubjectId())
                            && java.util.Objects.equals(description, task.getDescription()))
                    .findFirst()
                    .orElse(null);
        }

        private void addTask(StudyTask task) {
            tasks.add(task);
            addToScheduleState(task);
        }

        private void addToScheduleState(StudyTask task) {
            LocalDate date = task.getScheduledDate();
            if (date == null || date.isBefore(today)
                    || "COMPLETED".equalsIgnoreCase(task.getStatus())) {
                return;
            }
            if (task.getStartTime() == null || task.getEndTime() == null
                    || !task.getEndTime().isAfter(task.getStartTime())) {
                unavailableDates.add(date);
                int estimatedMinutes = task.getEstimatedMinutes() == null
                        ? 0
                        : Math.max(0, task.getEstimatedMinutes());
                minutesByDate.merge(date, estimatedMinutes, Integer::sum);
                return;
            }
            int scheduledDuration = Math.toIntExact(
                    Duration.between(task.getStartTime(), task.getEndTime()).toMinutes());
            int estimatedMinutes = task.getEstimatedMinutes() == null
                    ? 0
                    : Math.max(0, task.getEstimatedMinutes());
            int minutes = Math.max(scheduledDuration, estimatedMinutes);
            minutesByDate.merge(date, minutes, Integer::sum);
            slotsByDate.computeIfAbsent(date, ignored -> new ArrayList<>())
                    .add(new TimeSlot(task.getStartTime(), task.getEndTime()));
        }
    }
}
