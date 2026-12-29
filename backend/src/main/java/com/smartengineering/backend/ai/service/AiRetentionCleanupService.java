package com.smartengineering.backend.ai.service;

import com.smartengineering.backend.ai.dao.AiCacheDAO;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.logging.Logger;

@Service
@Profile("!roadmap")
public class AiRetentionCleanupService {

    static final int BATCH_SIZE = 500;
    static final int MAX_BATCHES_PER_RUN = 20;

    private static final Logger LOGGER =
            Logger.getLogger(AiRetentionCleanupService.class.getName());

    private final AiCacheDAO cacheDAO;

    public AiRetentionCleanupService(AiCacheDAO cacheDAO) {
        this.cacheDAO = Objects.requireNonNull(cacheDAO, "cacheDAO");
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "UTC")
    public void cleanupExpiredCacheDaily() {
        long deleted = cleanupExpiredCacheAt(Instant.now());
        if (deleted > 0) {
            LOGGER.info(() -> "Deleted " + deleted + " expired AI cache rows.");
        }
    }

    long cleanupExpiredCacheAt(Instant cutoff) {
        Objects.requireNonNull(cutoff, "cutoff");
        long deletedTotal = 0;
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            int deletedBatch = cacheDAO.deleteExpiredBatch(cutoff, BATCH_SIZE);
            deletedTotal += deletedBatch;
            if (deletedBatch < BATCH_SIZE) {
                break;
            }
        }
        return deletedTotal;
    }
}
