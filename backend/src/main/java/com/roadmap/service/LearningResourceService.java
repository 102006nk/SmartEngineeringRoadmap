package com.roadmap.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.roadmap.dao.LearningResourceDAO;
import com.roadmap.model.LearningResource;

@Service
public class LearningResourceService {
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
        return learningResourceDAO.findFiltered(
                subjectId, skillId, difficulty, searchTerm, resourceType);
    }
}
