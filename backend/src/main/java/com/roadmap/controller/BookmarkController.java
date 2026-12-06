package com.roadmap.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.model.StudentResourceProgress;
import com.roadmap.security.AuthenticatedUserIdProvider;
import com.roadmap.service.ResourceProgressService;

@RestController
@RequestMapping("/api/resource-progress")
@org.springframework.context.annotation.Profile("roadmap")
public class BookmarkController {
    private final ResourceProgressService resourceProgressService;
    private final AuthenticatedUserIdProvider userIdProvider;

    public BookmarkController(ResourceProgressService resourceProgressService,
                               AuthenticatedUserIdProvider userIdProvider) {
        this.resourceProgressService = resourceProgressService;
        this.userIdProvider = userIdProvider;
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
        return userIdProvider.getAuthenticatedUserId();
    }
}
