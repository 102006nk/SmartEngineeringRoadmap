package com.roadmap.controller;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.model.StudentResourceProgress;
import com.roadmap.service.ResourceProgressService;

@RestController
@RequestMapping("/api/resource-progress")
public class BookmarkController {
    private final ResourceProgressService resourceProgressService;
    private final ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    public BookmarkController(ResourceProgressService resourceProgressService,
                               ObjectProvider<StudentProfileService> studentProfileServiceProvider) {
        this.resourceProgressService = resourceProgressService;
        this.studentProfileServiceProvider = studentProfileServiceProvider;
    }

    @PutMapping("/{resourceId}/bookmark")
    public void bookmark(@PathVariable int resourceId) {
        resourceProgressService.setBookmark(currentUserId(), resourceId, true);
    }

    @DeleteMapping("/{resourceId}/bookmark")
    public void removeBookmark(@PathVariable int resourceId) {
        resourceProgressService.setBookmark(currentUserId(), resourceId, false);
    }

    @PutMapping("/{resourceId}/status")
    public void updateStatus(@PathVariable int resourceId,
                             @RequestParam String status) {
        resourceProgressService.updateCompletionStatus(currentUserId(), resourceId, status);
    }

    @GetMapping
    public List<StudentResourceProgress> getProgress() {
        return resourceProgressService.getProgress(currentUserId());
    }

    @GetMapping("/bookmarks")
    public List<StudentResourceProgress> getBookmarks() {
        return resourceProgressService.getBookmarkedResources(currentUserId());
    }

    @GetMapping("/completed/count")
    public int getCompletedCount() {
        return resourceProgressService.getCompletedResourcesCount(currentUserId());
    }

    private int currentUserId() {
        StudentProfileService profileService = studentProfileServiceProvider.getIfAvailable();
        if (profileService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Student profile integration is not configured");
        }
        StudentProfile profile = profileService.getStudentProfile();
        if (profile == null || profile.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No authenticated student profile");
        }
        return profile.userId();
    }
}
