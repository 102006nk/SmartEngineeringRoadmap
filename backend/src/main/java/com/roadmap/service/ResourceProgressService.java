package com.roadmap.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.roadmap.dao.StudentResourceProgressDAO;
import com.roadmap.model.StudentResourceProgress;

@Service
public class ResourceProgressService {
    private final StudentResourceProgressDAO progressDAO;

    public ResourceProgressService(StudentResourceProgressDAO progressDAO) {
        this.progressDAO = progressDAO;
    }

    public void setBookmark(int userId, int resourceId, boolean bookmarked) {
        progressDAO.upsert(userId, resourceId, bookmarked, null);
    }

    public void updateCompletionStatus(int userId, int resourceId, String status) {
        if (!List.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED").contains(status)) {
            throw new IllegalArgumentException("Invalid completion status: " + status);
        }
        progressDAO.upsert(userId, resourceId, null, status);
    }

    public List<StudentResourceProgress> getBookmarkedResources(int userId) {
        return progressDAO.findBookmarkedByUserId(userId);
    }

    public int getCompletedResourcesCount(int userId) {
        return progressDAO.countCompletedByUserId(userId);
    }
}
