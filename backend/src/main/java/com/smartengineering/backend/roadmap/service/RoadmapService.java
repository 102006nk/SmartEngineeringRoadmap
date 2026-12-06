package com.smartengineering.backend.roadmap.service;

import com.smartengineering.backend.roadmap.dao.RoadmapDAO;
import com.smartengineering.backend.roadmap.model.RoadmapResponse;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class RoadmapService {

    private final RoadmapDAO roadmapDAO;

    public RoadmapService(RoadmapDAO roadmapDAO) {
        this.roadmapDAO = roadmapDAO;
    }

    public List<RoadmapResponse> getRoadmapsForUser(long userId) {
        return roadmapDAO.findByUserId(userId);
    }
}
