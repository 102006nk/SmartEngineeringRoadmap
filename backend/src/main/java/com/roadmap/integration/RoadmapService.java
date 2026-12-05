package com.roadmap.integration;

import java.util.List;

public interface RoadmapService {
    Integer getActiveRoadmap();
    List<RoadmapItem> getPendingRoadmapItems();
    List<RoadmapItem> getRoadmapItemsByRoadmapId(int roadmapId);
}
