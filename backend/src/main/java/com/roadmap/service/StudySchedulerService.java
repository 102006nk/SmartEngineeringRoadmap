package com.roadmap.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.roadmap.dao.StudyTaskDAO;
import com.roadmap.dao.SubjectDAO;
import com.roadmap.integration.RoadmapItem;
import com.roadmap.model.StudyTask;
import com.roadmap.model.Subject;

@Service
public class StudySchedulerService {
    private final StudyTaskDAO studyTaskDAO;
    private final SubjectDAO subjectDAO;

    public StudySchedulerService(StudyTaskDAO studyTaskDAO, SubjectDAO subjectDAO) {
        this.studyTaskDAO = studyTaskDAO;
        this.subjectDAO = subjectDAO;
    }

    public int generateSchedule(int userId, Integer roadmapId, int branchId, int semesterId,
                                int dailyStudyHours, List<RoadmapItem> pendingItems) {
        if (dailyStudyHours <= 0) {
            throw new IllegalArgumentException("dailyStudyHours must be greater than zero");
        }

        List<Subject> subjects = subjectDAO.findByBranchAndSemester(branchId, semesterId);
        int availableMinutes = dailyStudyHours * 60;
        LocalDate date = LocalDate.now();
        LocalTime nextStart = LocalTime.of(9, 0);
        int created = 0;

        for (RoadmapItem item : pendingItems) {
            int remaining = item.estimatedMinutes();
            while (remaining > 0) {
                int sessionMinutes = Math.min(45, remaining);
                if (sessionMinutes > availableMinutes) {
                    sessionMinutes = availableMinutes;
                }
                if (sessionMinutes <= 0) {
                    date = date.plusDays(1);
                    availableMinutes = dailyStudyHours * 60;
                    nextStart = LocalTime.of(9, 0);
                    continue;
                }

                LocalTime end = nextStart.plusMinutes(sessionMinutes);
                String title = remaining == item.estimatedMinutes()
                        ? item.title()
                        : item.title() + " (continued)";
                StudyTask task = new StudyTask();
                task.setUserId(userId);
                task.setRoadmapId(roadmapId);
                task.setSubjectId(item.subjectId());
                task.setTaskTitle(title);
                task.setDescription(item.description());
                task.setScheduledDate(date);
                task.setStartTime(nextStart);
                task.setEndTime(end);
                task.setEstimatedMinutes(sessionMinutes);
                task.setPriority(normalizePriority(item.priority()));
                task.setStatus("PENDING");

                if (!studyTaskDAO.existsDuplicate(userId, roadmapId, title, date)) {
                    studyTaskDAO.insert(task);
                    created++;
                }

                remaining -= sessionMinutes;
                availableMinutes -= sessionMinutes;
                nextStart = end.plusMinutes(15);
                if (nextStart.plusMinutes(45).isAfter(LocalTime.of(22, 0))) {
                    date = date.plusDays(1);
                    availableMinutes = dailyStudyHours * 60;
                    nextStart = LocalTime.of(9, 0);
                }
            }
        }
        return created;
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

    public void updateTaskStatus(int taskId, int userId, String status) {
        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED").contains(status)) {
            throw new IllegalArgumentException("Invalid study task status: " + status);
        }
        if (!studyTaskDAO.updateStatus(taskId, userId, status)) {
            throw new IllegalArgumentException("Task not found for user");
        }
    }

    public int getCompletedTasksCount(int userId) {
        return studyTaskDAO.countByStatus(userId, "COMPLETED");
    }

    public int getPendingTasksCount(int userId) {
        return studyTaskDAO.countByStatus(userId, "PENDING");
    }

    private String normalizePriority(String priority) {
        if (priority == null) {
            return "MEDIUM";
        }
        return switch (priority.toUpperCase()) {
            case "LOW", "MEDIUM", "HIGH" -> priority.toUpperCase();
            default -> "MEDIUM";
        };
    }
}
