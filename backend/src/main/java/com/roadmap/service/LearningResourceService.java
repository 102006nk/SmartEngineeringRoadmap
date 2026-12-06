package com.roadmap.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.dao.LearningResourceDAO;
import com.roadmap.model.LearningResource;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class LearningResourceService {
    private static final List<String> RESOURCE_TYPES = List.of(
            "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION");
    private static final List<String> DIFFICULTIES = List.of(
            "BEGINNER", "INTERMEDIATE", "ADVANCED");

    private final LearningResourceDAO learningResourceDAO;

    public LearningResourceService(LearningResourceDAO learningResourceDAO) {
        this.learningResourceDAO = learningResourceDAO;
    }

    public List<LearningResource> getAllResources() {
        return learningResourceDAO.findAll();
    }

    public List<LearningResource> getResourcesBySubjectId(int subjectId) {
        return learningResourceDAO.findBySubjectId(subjectId);
    }

    public List<LearningResource> getResourcesBySkillId(int skillId) {
        return learningResourceDAO.findBySkillId(skillId);
    }

    public List<LearningResource> filterResources(Integer subjectId, Integer skillId, String difficulty) {
        return learningResourceDAO.findFiltered(subjectId, skillId, difficulty);
    }

    public List<LearningResource> filterResources(Integer subjectId, Integer skillId,
                                                  String difficulty, String searchTerm) {
        return learningResourceDAO.findFiltered(subjectId, skillId, difficulty, searchTerm);
    }

    public List<LearningResource> filterResources(Integer subjectId, Integer skillId,
                                                  String difficulty, String searchTerm,
                                                  String resourceType) {
        validateFilter(difficulty, DIFFICULTIES, "difficulty");
        validateFilter(resourceType, RESOURCE_TYPES, "resource type");
        return learningResourceDAO.findFiltered(
                subjectId, skillId, difficulty, searchTerm, resourceType);
    }

    private void validateFilter(String value, List<String> allowed, String label) {
        if (value == null || value.isBlank()) {
            return;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid " + label + ": " + value + ". Allowed values: " + allowed);
        }
    }
}
