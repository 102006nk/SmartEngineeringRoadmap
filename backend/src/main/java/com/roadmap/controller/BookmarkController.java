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
import com.roadmap.service.ResourceProgressService;

@RestController
@RequestMapping("/api/resource-progress")
public class BookmarkController {
    private final ResourceProgressService resourceProgressService;

    public BookmarkController(ResourceProgressService resourceProgressService) {
        this.resourceProgressService = resourceProgressService;
    }

    @PutMapping("/{resourceId}/bookmark")
    public void bookmark(@PathVariable int resourceId,
                         @RequestParam int userId) {
        resourceProgressService.setBookmark(userId, resourceId, true);
    }

    @DeleteMapping("/{resourceId}/bookmark")
    public void removeBookmark(@PathVariable int resourceId,
                               @RequestParam int userId) {
        resourceProgressService.setBookmark(userId, resourceId, false);
    }

    @PutMapping("/{resourceId}/status")
    public void updateStatus(@PathVariable int resourceId,
                             @RequestParam int userId,
                             @RequestParam String status) {
        resourceProgressService.updateCompletionStatus(userId, resourceId, status);
    }

    @GetMapping("/bookmarks")
    public List<StudentResourceProgress> getBookmarks(@RequestParam int userId) {
        return resourceProgressService.getBookmarkedResources(userId);
    }

    @GetMapping("/completed/count")
    public int getCompletedCount(@RequestParam int userId) {
        return resourceProgressService.getCompletedResourcesCount(userId);
    }
}
