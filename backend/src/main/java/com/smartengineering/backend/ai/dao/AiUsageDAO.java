package com.smartengineering.backend.ai.dao;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.logging.Level;
import java.util.logging.Logger;

@Repository
@Profile("!roadmap")
public class AiUsageDAO {

    private static final Logger LOGGER =
            Logger.getLogger(AiUsageDAO.class.getName());

    private final JdbcTemplate jdbcTemplate;

    public AiUsageDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void record(
            long userId,
            String featureType,
            String sourceMode,
            String modelName,
            Integer promptTokens,
            Integer outputTokens,
            long latencyMs,
            String status) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO ai_usage_logs
                        (user_id, feature_type, source_mode, model_name,
                         prompt_tokens, output_tokens, latency_ms, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    userId,
                    featureType,
                    sourceMode,
                    modelName,
                    promptTokens,
                    outputTokens,
                    Math.max(0, latencyMs),
                    status
            );
        } catch (DataAccessException exception) {
            LOGGER.log(Level.WARNING,
                    "Unable to record AI usage log (continuing without failing request): "
                            + exception.getMessage());
        }
    }
}
