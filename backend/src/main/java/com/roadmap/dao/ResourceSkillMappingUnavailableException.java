package com.roadmap.dao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(
        code = HttpStatus.CONFLICT,
        reason = "The current database schema does not map learning resources to skills")
public class ResourceSkillMappingUnavailableException extends RuntimeException {
    public ResourceSkillMappingUnavailableException() {
        super("The current database schema does not map learning resources to skills");
    }
}
