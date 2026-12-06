package com.roadmap.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.roadmap.dao.StudentResourceProgressDAO;
import com.roadmap.model.StudentResourceProgress;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class ResourceProgressService {
    private final StudentResourceProgressDAO progressDAO;

    public ResourceProgressService(StudentResourceProgressDAO progressDAO) {
        this.progressDAO = progressDAO;
    }

    public void setBookmark(int userId, int resourceId, boolean bookmarked) {
        progressDAO.upsert(userId, resourceId, bookmarked, null);
    }

    public void updateCompletionStatus(int userId, int resourceId, String status) {
        if (status == null) {
            throw new IllegalArgumentException("Completion status is required");
        }
        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED").contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid completion status: " + status);
        }
        progressDAO.upsert(userId, resourceId, null, normalizedStatus);
    }

    public List<StudentResourceProgress> getBookmarkedResources(int userId) {
        return progressDAO.findBookmarkedByUserId(userId);
    }

    public List<StudentResourceProgress> getProgress(int userId) {
        return progressDAO.findByUserId(userId);
    }

    public int getCompletedResourcesCount(int userId) {
        return progressDAO.countCompletedByUserId(userId);
    }
}
