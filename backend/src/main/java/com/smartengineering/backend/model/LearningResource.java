package com.smartengineering.backend.model;

public class LearningResource {

    // Variables
    private int id;
    private String title;
    private String description;
    private String resourceType;
    private String resourceUrl;
    private String subject;

    // Constructor
    public LearningResource(int id, String title, String description,
            String resourceType, String resourceUrl, String subject) {

        this.id = id;
        this.title = title;
        this.description = description;
        this.resourceType = resourceType;
        this.resourceUrl = resourceUrl;
        this.subject = subject;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceUrl() {
        return resourceUrl;
    }

    public String getSubject() {
        return subject;
    }

    // Setters
    public void setId(int id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public void setResourceUrl(String resourceUrl) {
        this.resourceUrl = resourceUrl;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }
}

