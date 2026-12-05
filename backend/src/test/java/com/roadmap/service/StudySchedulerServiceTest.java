package com.roadmap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.dao.StudyTaskDAO;
import com.roadmap.dao.SubjectDAO;
import com.roadmap.integration.RoadmapItem;
import com.roadmap.integration.RoadmapService;
import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.model.StudyTask;
import com.roadmap.model.Subject;

@ExtendWith(MockitoExtension.class)
class StudySchedulerServiceTest {
    @Mock
    private StudyTaskDAO studyTaskDAO;

    @Mock
    private SubjectDAO subjectDAO;

    @Mock
    private ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    @Mock
    private ObjectProvider<RoadmapService> roadmapServiceProvider;

    @Mock
    private StudentProfileService studentProfileService;

    @Mock
    private RoadmapService roadmapService;

    private StudySchedulerService schedulerService;

    @BeforeEach
    void setUp() {
        schedulerService = new StudySchedulerService(
                studyTaskDAO, subjectDAO, studentProfileServiceProvider, roadmapServiceProvider);
    }

    @Test
    void generatesSessionsFromProfileAndActiveRoadmapAcrossDays() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 100, "PENDING", "HIGH"));
        configureIntegrations(items, List.of(), false);

        assertEquals(3, schedulerService.generateSchedule());

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskDAO, org.mockito.Mockito.times(3)).insert(taskCaptor.capture());
        List<StudyTask> tasks = taskCaptor.getAllValues();
        assertEquals(List.of("Algorithms", "Algorithms (continued)", "Algorithms (continued 3)"),
                tasks.stream().map(StudyTask::getTaskTitle).toList());
        assertEquals(List.of(45, 45, 10),
                tasks.stream().map(StudyTask::getEstimatedMinutes).toList());
        assertEquals(LocalDate.now(), tasks.get(0).getScheduledDate());
        assertEquals(LocalDate.now().plusDays(1), tasks.get(1).getScheduledDate());
        assertEquals(tasks.get(1).getScheduledDate(), tasks.get(2).getScheduledDate());
        assertEquals(LocalTime.of(9, 0), tasks.get(1).getStartTime());
        assertEquals(LocalTime.of(10, 0), tasks.get(2).getStartTime());
        verify(studyTaskDAO).lockRoadmapForSchedule(12, 41);
    }

    @Test
    void skipsExistingTaskSessionsWhenScheduleIsGeneratedAgain() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 90, "IN_PROGRESS", "HIGH"));
        StudyTask existing = task("Algorithms", 45, LocalDate.now(), LocalTime.of(9, 0));
        StudyTask continuation = task(
                "Algorithms (continued)", 45, LocalDate.now().plusDays(1), LocalTime.of(9, 0));
        configureIntegrations(items, List.of(existing, continuation), true);

        assertEquals(0, schedulerService.generateSchedule());

        verify(studyTaskDAO, never()).insert(org.mockito.ArgumentMatchers.any(StudyTask.class));
    }

    @Test
    void avoidsExistingSessionsAndStaysWithinTheDailyHoursLimit() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 45, "PENDING", "HIGH"));
        StudyTask existing = task("Other task", 45, LocalDate.now(), LocalTime.of(9, 0));
        configureIntegrations(items, List.of(existing), false);

        assertEquals(1, schedulerService.generateSchedule());

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskDAO).insert(taskCaptor.capture());
        StudyTask generated = taskCaptor.getValue();
        assertEquals(LocalDate.now().plusDays(1), generated.getScheduledDate());
        assertEquals(LocalTime.of(9, 0), generated.getStartTime());
    }

    @Test
    void floorsFractionalDailyHoursToWholeMinutesAndCapsSessionLength() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 45, "PENDING", "HIGH"));
        configureIntegrations(items, List.of(), false);
        when(studentProfileService.getDailyStudyHours()).thenReturn(new BigDecimal("0.51"));

        assertEquals(2, schedulerService.generateSchedule());

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskDAO, org.mockito.Mockito.times(2)).insert(taskCaptor.capture());
        List<StudyTask> tasks = taskCaptor.getAllValues();
        assertEquals(List.of(30, 15), tasks.stream().map(StudyTask::getEstimatedMinutes).toList());
        assertEquals(LocalDate.now(), tasks.get(0).getScheduledDate());
        assertEquals(LocalDate.now().plusDays(1), tasks.get(1).getScheduledDate());
    }

    @Test
    void reportsMissingProfileIntegration() {
        when(studentProfileServiceProvider.getIfAvailable()).thenReturn(null);

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> schedulerService.generateSchedule());

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(studyTaskDAO, never()).insert(org.mockito.ArgumentMatchers.any(StudyTask.class));
    }

    @Test
    void reportsMissingRoadmapIntegration() {
        when(studentProfileServiceProvider.getIfAvailable()).thenReturn(studentProfileService);
        when(studentProfileService.getStudentProfile())
                .thenReturn(new StudentProfile(12, 3, 2, BigDecimal.valueOf(4)));
        when(studentProfileService.getDailyStudyHours()).thenReturn(BigDecimal.ONE);
        when(roadmapServiceProvider.getIfAvailable()).thenReturn(null);

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> schedulerService.generateSchedule());

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }

    @Test
    void rejectsRoadmapItemsWithoutSubjectMappings() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", null, 45, "PENDING", "HIGH"));
        when(studentProfileServiceProvider.getIfAvailable()).thenReturn(studentProfileService);
        when(studentProfileService.getStudentProfile())
                .thenReturn(new StudentProfile(12, 3, 2, BigDecimal.valueOf(4)));
        when(studentProfileService.getDailyStudyHours()).thenReturn(BigDecimal.ONE);
        when(roadmapServiceProvider.getIfAvailable()).thenReturn(roadmapService);
        when(roadmapService.getActiveRoadmap()).thenReturn(41);
        when(roadmapService.getPendingRoadmapItems()).thenReturn(items);
        when(studyTaskDAO.lockRoadmapForSchedule(12, 41)).thenReturn(true);
        Subject subject = new Subject();
        subject.setSubjectId(5);
        when(subjectDAO.findByBranchAndSemester(3, 2)).thenReturn(List.of(subject));

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> schedulerService.generateSchedule());

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(studyTaskDAO, never()).insert(org.mockito.ArgumentMatchers.any(StudyTask.class));
    }

    @Test
    void completedTasksDoNotBlockNewStudySessions() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 45, "IN_PROGRESS", "HIGH"));
        StudyTask completed = task("Other task", 60, LocalDate.now(), LocalTime.of(9, 0));
        completed.setStatus("COMPLETED");
        configureIntegrations(items, List.of(completed), false);

        assertEquals(1, schedulerService.generateSchedule());

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskDAO).insert(taskCaptor.capture());
        assertEquals(101, taskCaptor.getValue().getRoadmapItemId());
        assertEquals(LocalDate.now(), taskCaptor.getValue().getScheduledDate());
        assertEquals(LocalTime.of(9, 0), taskCaptor.getValue().getStartTime());
    }

    @Test
    void completedSessionDoesNotPushRemainingSessionsToALaterTime() {
        List<RoadmapItem> items =
                List.of(new RoadmapItem(
                        101, 5, "Algorithms", "Study algorithms", 5, 90, "IN_PROGRESS", "HIGH"));
        StudyTask completed = task("Algorithms", 45, LocalDate.now(), LocalTime.of(9, 0));
        completed.setStatus("COMPLETED");
        configureIntegrations(items, List.of(completed), false);
        when(studyTaskDAO.existsDuplicate(
                12, 41, "Algorithms", 5, "Study algorithms")).thenReturn(true);

        assertEquals(1, schedulerService.generateSchedule());

        ArgumentCaptor<StudyTask> taskCaptor = ArgumentCaptor.forClass(StudyTask.class);
        verify(studyTaskDAO).insert(taskCaptor.capture());
        assertEquals("Algorithms (continued)", taskCaptor.getValue().getTaskTitle());
        assertEquals(LocalTime.of(9, 0), taskCaptor.getValue().getStartTime());
    }

    private void configureIntegrations(List<RoadmapItem> items, List<StudyTask> existingTasks,
                                       boolean duplicate) {
        when(studentProfileServiceProvider.getIfAvailable()).thenReturn(studentProfileService);
        when(studentProfileService.getStudentProfile())
                .thenReturn(new StudentProfile(12, 3, 2, BigDecimal.valueOf(4)));
        when(studentProfileService.getDailyStudyHours()).thenReturn(BigDecimal.ONE);
        when(roadmapServiceProvider.getIfAvailable()).thenReturn(roadmapService);
        when(roadmapService.getActiveRoadmap()).thenReturn(41);
        when(roadmapService.getPendingRoadmapItems()).thenReturn(items);
        when(studyTaskDAO.lockRoadmapForSchedule(12, 41)).thenReturn(true);
        when(studyTaskDAO.findByUserIdForSchedule(12)).thenReturn(existingTasks);
        Subject subject = new Subject();
        subject.setSubjectId(5);
        when(subjectDAO.findByBranchAndSemester(3, 2)).thenReturn(List.of(subject));
        when(studyTaskDAO.existsDuplicate(anyInt(), anyInt(), anyString(), anyInt(), anyString()))
                .thenReturn(duplicate);
    }

    private StudyTask task(String title, int minutes, LocalDate date, LocalTime startTime) {
        StudyTask task = new StudyTask();
        task.setUserId(12);
        task.setRoadmapId(41);
        task.setSubjectId(5);
        task.setTaskTitle(title);
        task.setDescription("Study algorithms");
        task.setScheduledDate(date);
        task.setStartTime(startTime);
        task.setEndTime(startTime.plusMinutes(minutes));
        task.setEstimatedMinutes(minutes);
        task.setPriority("MEDIUM");
        task.setStatus("PENDING");
        return task;
    }
}
