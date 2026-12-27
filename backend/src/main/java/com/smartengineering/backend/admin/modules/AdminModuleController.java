package com.smartengineering.backend.admin.modules;

import com.smartengineering.backend.admin.modules.AdminModuleModels.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@RestController
@RequestMapping("/api/admin")
@org.springframework.context.annotation.Profile("!roadmap")
public class AdminModuleController {
    private static final Logger LOGGER =
            Logger.getLogger(AdminModuleController.class.getName());
    private final AdminModuleDAO dao;

    public AdminModuleController(AdminModuleDAO dao) {
        this.dao = dao;
    }

    @GetMapping("/users")
    public List<AdminUser> users() {
        return dao.findUsers();
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(
            @jakarta.validation.Valid @RequestBody CreateUserRequest request) {
        try {
            long userId = dao.createUser(request);
            return ResponseEntity.ok(userId);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("detail", exception.getMessage()));
        }
    }

    @PutMapping("/users/{userId}")
    public ResponseEntity<Void> updateUser(
            @PathVariable long userId,
            @jakarta.validation.Valid @RequestBody UpdateUserRequest request) {
        return dao.updateUser(userId, request)
                ? ResponseEntity.ok().build()
                : ResponseEntity.badRequest().build();
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable long userId) {
        return dao.deleteUser(userId)
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).build();
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<Void> updateRole(
            @PathVariable long userId,
            @jakarta.validation.Valid @RequestBody RoleUpdateRequest request) {
        if (!dao.updateUserRole(userId, request.role().toUpperCase())) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).build();
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/content")
    public ContentOverview content() {
        logRequest("GET", "/api/admin/content", null);
        return dao.findContent();
    }

    @PostMapping("/content/resources")
    public ResponseEntity<Integer> createResource(
            @jakarta.validation.Valid @RequestBody ResourceRequest request) {
        logRequest("POST", "/api/admin/content/resources", request);
        int id = dao.createResource(request);
        return id > 0 ? ResponseEntity.ok(id) : ResponseEntity.badRequest().build();
    }

    @PutMapping("/content/resources/{resourceId}")
    public ResponseEntity<Void> updateResource(
            @PathVariable int resourceId,
            @jakarta.validation.Valid @RequestBody ResourceRequest request) {
        logRequest("PUT", "/api/admin/content/resources/" + resourceId, request);
        return dao.updateResource(resourceId, request)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/content/resources/{resourceId}")
    public ResponseEntity<Void> deleteResource(@PathVariable int resourceId) {
        logRequest("DELETE", "/api/admin/content/resources/" + resourceId, null);
        return dao.deleteResource(resourceId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/content/careers")
    public ResponseEntity<?> createCareer(
            @jakarta.validation.Valid @RequestBody CareerRequest request) {
        logRequest("POST", "/api/admin/content/careers", request);
        try {
            int id = dao.createCareer(request);
            return id > 0
                    ? ResponseEntity.ok(id)
                    : ResponseEntity.badRequest().build();
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "detail",
                    "A career with this name already exists."
            ));
        }
    }

    @PutMapping("/content/careers/{careerId}")
    public ResponseEntity<?> updateCareer(
            @PathVariable int careerId,
            @jakarta.validation.Valid @RequestBody CareerRequest request) {
        logRequest("PUT", "/api/admin/content/careers/" + careerId, request);
        try {
            return dao.updateCareer(careerId, request)
                    ? ResponseEntity.ok().build()
                    : ResponseEntity.notFound().build();
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "detail",
                    "A career with this name already exists."
            ));
        }
    }

    @DeleteMapping("/content/careers/{careerId}")
    public ResponseEntity<Void> deleteCareer(@PathVariable int careerId) {
        logRequest("DELETE", "/api/admin/content/careers/" + careerId, null);
        return dao.deleteCareer(careerId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/content/careers/{careerId}/skills")
    public List<CareerSkillItem> careerSkills(@PathVariable int careerId) {
        logRequest(
                "GET",
                "/api/admin/content/careers/" + careerId + "/skills",
                null
        );
        return dao.findCareerSkills(careerId);
    }

    @PostMapping("/content/careers/{careerId}/skills")
    public ResponseEntity<?> assignCareerSkill(
            @PathVariable int careerId,
            @jakarta.validation.Valid
            @RequestBody CareerSkillAssignmentRequest request) {
        logRequest(
                "POST",
                "/api/admin/content/careers/" + careerId + "/skills",
                request
        );
        try {
            CareerSkillItem association = dao.assignCareerSkill(
                    careerId,
                    request.skillId()
            );
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(association);
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "detail",
                    "This skill is already associated with the selected career."
            ));
        }
    }

    @PutMapping("/content/careers/{careerId}/skills")
    public List<CareerSkillItem> replaceCareerSkills(
            @PathVariable int careerId,
            @jakarta.validation.Valid
            @RequestBody CareerSkillsRequest request) {
        logRequest(
                "PUT",
                "/api/admin/content/careers/" + careerId + "/skills",
                request
        );
        return dao.replaceCareerSkills(careerId, request.skillIds());
    }

    @DeleteMapping("/content/careers/{careerId}/skills/{skillId}")
    public ResponseEntity<Void> removeCareerSkill(
            @PathVariable int careerId,
            @PathVariable int skillId) {
        logRequest(
                "DELETE",
                "/api/admin/content/careers/" + careerId + "/skills/"
                        + skillId,
                null
        );
        return dao.removeCareerSkill(careerId, skillId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/content/roadmaps")
    public List<RoadmapItem> roadmaps() {
        logRequest("GET", "/api/admin/content/roadmaps", null);
        return dao.findRoadmaps();
    }

    @PostMapping("/content/roadmaps")
    public ResponseEntity<Integer> createRoadmap(
            @jakarta.validation.Valid @RequestBody RoadmapRequest request) {
        logRequest("POST", "/api/admin/content/roadmaps", request);
        return ResponseEntity.ok(dao.createRoadmap(request));
    }

    @PutMapping("/content/roadmaps/{roadmapId}")
    public ResponseEntity<Void> updateRoadmap(
            @PathVariable int roadmapId,
            @jakarta.validation.Valid @RequestBody RoadmapRequest request) {
        logRequest("PUT", "/api/admin/content/roadmaps/" + roadmapId, request);
        return dao.updateRoadmap(roadmapId, request)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/content/roadmaps/{roadmapId}")
    public ResponseEntity<Void> deleteRoadmap(@PathVariable int roadmapId) {
        logRequest("DELETE", "/api/admin/content/roadmaps/" + roadmapId, null);
        return dao.deleteRoadmap(roadmapId)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/content/roadmap-items")
    public List<RoadmapStep> roadmapItems() {
        logRequest("GET", "/api/admin/content/roadmap-items", null);
        return dao.findRoadmapSteps();
    }

    @PostMapping("/content/roadmap-items")
    public ResponseEntity<Integer> createRoadmapItem(
            @jakarta.validation.Valid @RequestBody RoadmapStepRequest request) {
        logRequest("POST", "/api/admin/content/roadmap-items", request);
        return ResponseEntity.ok(dao.createRoadmapStep(request));
    }

    @PutMapping("/content/roadmap-items/{itemId}")
    public ResponseEntity<Void> updateRoadmapItem(
            @PathVariable int itemId,
            @jakarta.validation.Valid @RequestBody RoadmapStepRequest request) {
        logRequest("PUT", "/api/admin/content/roadmap-items/" + itemId, request);
        return dao.updateRoadmapStep(itemId, request)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/content/roadmap-items/{itemId}")
    public ResponseEntity<Void> deleteRoadmapItem(@PathVariable int itemId) {
        logRequest("DELETE", "/api/admin/content/roadmap-items/" + itemId, null);
        return dao.deleteRoadmapStep(itemId)
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/branches")
    public java.util.List<AdminModuleModels.BranchItem> branches() {
        return dao.findBranches();
    }

    @PostMapping("/branches")
    public ResponseEntity<Integer> createBranch(
            @jakarta.validation.Valid @RequestBody AdminModuleModels.BranchRequest request) {
        int id = dao.createBranch(request);
        return id > 0 ? ResponseEntity.ok(id) : ResponseEntity.badRequest().build();
    }

    @PutMapping("/branches/{branchId}")
    public ResponseEntity<Void> updateBranch(
            @PathVariable int branchId,
            @jakarta.validation.Valid @RequestBody AdminModuleModels.BranchRequest request) {
        return dao.updateBranch(branchId, request)
                ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }

    @DeleteMapping("/branches/{branchId}")
    public ResponseEntity<Void> deleteBranch(@PathVariable int branchId) {
        return dao.deleteBranch(branchId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/semesters")
    public java.util.List<AdminModuleModels.SemesterItem> semesters() {
        return dao.findSemesters();
    }

    @PostMapping("/semesters")
    public ResponseEntity<Integer> createSemester(
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SemesterRequest request) {
        int id = dao.createSemester(request);
        return id > 0 ? ResponseEntity.ok(id) : ResponseEntity.badRequest().build();
    }

    @PutMapping("/semesters/{semesterId}")
    public ResponseEntity<Void> updateSemester(
            @PathVariable int semesterId,
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SemesterRequest request) {
        return dao.updateSemester(semesterId, request)
                ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }

    @DeleteMapping("/semesters/{semesterId}")
    public ResponseEntity<Void> deleteSemester(@PathVariable int semesterId) {
        return dao.deleteSemester(semesterId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/subjects")
    public java.util.List<AdminModuleModels.SubjectItem> subjects() {
        logRequest("GET", "/api/admin/subjects", null);
        return dao.findSubjects();
    }

    @PostMapping("/subjects")
    public ResponseEntity<Integer> createSubject(
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SubjectRequest request) {
        logRequest("POST", "/api/admin/subjects", request);
        int id = dao.createSubject(request);
        return id > 0 ? ResponseEntity.ok(id) : ResponseEntity.badRequest().build();
    }

    @PutMapping("/subjects/{subjectId}")
    public ResponseEntity<Void> updateSubject(
            @PathVariable int subjectId,
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SubjectRequest request) {
        logRequest("PUT", "/api/admin/subjects/" + subjectId, request);
        return dao.updateSubject(subjectId, request)
                ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }

    @DeleteMapping("/subjects/{subjectId}")
    public ResponseEntity<Void> deleteSubject(@PathVariable int subjectId) {
        logRequest("DELETE", "/api/admin/subjects/" + subjectId, null);
        return dao.deleteSubject(subjectId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/skills")
    public java.util.List<AdminModuleModels.SkillItem> skills() {
        return dao.findContent().skills();
    }

    @PostMapping("/skills")
    public ResponseEntity<Integer> createSkill(
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SkillRequest request) {
        int id = dao.createSkill(request);
        return id > 0 ? ResponseEntity.ok(id) : ResponseEntity.badRequest().build();
    }

    @PutMapping("/skills/{skillId}")
    public ResponseEntity<Void> updateSkill(
            @PathVariable int skillId,
            @jakarta.validation.Valid @RequestBody AdminModuleModels.SkillRequest request) {
        return dao.updateSkill(skillId, request)
                ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }

    @DeleteMapping("/skills/{skillId}")
    public ResponseEntity<Void> deleteSkill(@PathVariable int skillId) {
        return dao.deleteSkill(skillId)
                ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/analytics")
    public AnalyticsOverview analytics() {
        return dao.findAnalytics();
    }

    @GetMapping("/progress")
    public List<StudentProgress> studentProgress() {
        return dao.findStudentProgress();
    }

    @GetMapping("/activity")
    public List<ActivityEvent> activity() {
        return dao.findActivity();
    }

    @GetMapping("/reports/summary")
    public ReportOverview report() {
        return dao.findReport();
    }

    @GetMapping(
            value = "/reports/users.csv",
            produces = {"text/csv", "application/json"}
    )
    public ResponseEntity<String> usersCsv() {
        StringBuilder csv = new StringBuilder("User ID,Name,Email,Role,Created At\n");
        for (AdminUser user : dao.findUsers()) {
            csv.append(csvEscape(user.userId())).append(',')
                    .append(csvEscape(user.name())).append(',')
                    .append(csvEscape(user.email())).append(',')
                    .append(csvEscape(user.role())).append(',')
                    .append(csvEscape(user.createdAt())).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=smart-engineering-users.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.toString());
    }

    @GetMapping(
            value = "/reports/analytics.csv",
            produces = {"text/csv", "application/json"}
    )
    public ResponseEntity<String> analyticsCsv() {
        AnalyticsOverview analytics = dao.findAnalytics();
        String csv = """
                Metric,Value
                Total Users,%d
                Student Users,%d
                Administrators,%d
                Active Sessions,%d
                Student Profiles,%d
                Roadmaps,%d
                Tasks,%d
                Completed Tasks,%d
                Bookmarked Resources,%d
                Completed Resources,%d
                Careers,%d
                Learning Resources,%d
                Skills,%d
                """.formatted(
                analytics.totalUsers(),
                analytics.studentUsers(),
                analytics.adminUsers(),
                analytics.activeSessions(),
                analytics.totalProfiles(),
                analytics.totalRoadmaps(),
                analytics.totalTasks(),
                analytics.completedTasks(),
                analytics.bookmarkedResources(),
                analytics.completedResources(),
                analytics.totalCareers(),
                analytics.totalResources(),
                analytics.totalSkills()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=smart-engineering-analytics.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    private String csvEscape(Object value) {
        String text = value == null ? "" : value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private void logRequest(String method, String path, Object request) {
        LOGGER.fine(() -> "Admin request method=" + method
                + " path=" + path
                + (request == null ? "" : " dto=" + request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidRequest(
            IllegalArgumentException exception) {
        LOGGER.log(Level.WARNING, "Invalid admin request: {0}", exception.getMessage());
        return ResponseEntity.badRequest().body(Map.of(
                "detail",
                exception.getMessage() == null
                        ? "The request contains invalid data."
                        : exception.getMessage()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationFailure(
            MethodArgumentNotValidException exception) {
        LOGGER.log(Level.WARNING, "Admin request validation failed", exception);
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("The request contains invalid data.");
        return ResponseEntity.badRequest().body(Map.of("detail", detail));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate(
            DuplicateKeyException exception) {
        LOGGER.log(Level.WARNING, "Admin request violated a uniqueness constraint: {0}",
                exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "detail",
                "A record with these values already exists."
        ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrity(
            DataIntegrityViolationException exception) {
        LOGGER.log(Level.WARNING, "Admin request violated a database constraint: {0}",
                exception.getMessage());
        String detail = exception.getCause() == null
                && exception.getMessage() != null
                && !exception.getMessage().isBlank()
                ? exception.getMessage()
                : "The database rejected the change because of related records or invalid values.";
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "detail", detail
        ));
    }

    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<Map<String, String>> handleInvalidDaoRequest(
            InvalidDataAccessApiUsageException exception) {
        Throwable cause = exception.getMostSpecificCause();
        if (cause instanceof IllegalArgumentException invalidRequest) {
            LOGGER.log(Level.FINE, "Invalid Admin DAO request: {0}",
                    invalidRequest.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "detail",
                    invalidRequest.getMessage() == null
                            ? "The request contains invalid data."
                            : invalidRequest.getMessage()
            ));
        }
        LOGGER.log(Level.SEVERE, "Admin DAO request failed", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "detail",
                "The database could not complete this admin request. Check the server log for the underlying error."
        ));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> handleDatabaseFailure(
            DataAccessException exception) {
        LOGGER.log(Level.SEVERE, "Admin database request failed", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "detail",
                "The database could not complete this admin request. Check the server log for the underlying error."
        ));
    }
}
