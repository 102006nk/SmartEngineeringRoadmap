package com.smartengineering.backend.database;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSetupDocumentationTest {
    private static final List<String> AI_TABLES = List.of(
            "ai_generated_content",
            "ai_quiz_attempts",
            "ai_conversations",
            "ai_messages",
            "ai_usage_logs"
    );

    @Test
    void documentsFreshInstallImportsInRequiredOrder() throws IOException {
        Path repositoryRoot = findRepositoryRoot();
        String readme = Files.readString(repositoryRoot.resolve("backend/README.md"));
        String freshSetup = section(
                readme,
                "### Fresh installation (new MySQL 8.4 database)",
                "### Upgrading an existing database"
        );

        int baselineImport = freshSetup.indexOf("database\\database.sql");
        int careerMappingMigration = freshSetup.indexOf(
                "V12__career_skill_mappings.sql"
        );
        int aiMigration = freshSetup.indexOf("V13__ai_integration.sql");

        assertTrue(baselineImport >= 0, "Fresh setup must import the baseline schema");
        assertTrue(
                careerMappingMigration > baselineImport,
                "V12 must run after baseline seed data"
        );
        assertTrue(
                aiMigration > careerMappingMigration,
                "V13 must run after the baseline and V12"
        );
        assertTrue(
                freshSetup.contains("Do not run V2 through V11"),
                "Fresh setup must not reapply schema changes already in the baseline"
        );
    }

    @Test
    void documentsExistingDatabaseSafetyAndAiMigrationTables() throws IOException {
        Path repositoryRoot = findRepositoryRoot();
        String readme = Files.readString(repositoryRoot.resolve("backend/README.md"));
        String existingSetup = section(
                readme,
                "### Upgrading an existing database",
                "The following older-schema migrations are one-time changes."
        );
        String aiMigration = Files.readString(repositoryRoot.resolve(
                "database/migrations/V13__ai_integration.sql"
        ));

        assertTrue(
                existingSetup.contains("Do not import `database/database.sql`"),
                "Existing database instructions must prohibit importing the fresh baseline"
        );
        assertTrue(
                existingSetup.contains("partially created or mismatched table"),
                "Existing database instructions must warn against treating partial V13 as complete"
        );
        for (String table : AI_TABLES) {
            assertTrue(
                    aiMigration.contains("CREATE TABLE IF NOT EXISTS " + table + " ("),
                    "V13 must define the AI table " + table
            );
        }
    }

    private static String section(String document, String start, String end) {
        int startIndex = document.indexOf(start);
        int endIndex = document.indexOf(end, startIndex + start.length());
        assertTrue(startIndex >= 0, "Missing documentation heading: " + start);
        assertTrue(endIndex > startIndex, "Missing or out-of-order heading: " + end);
        return document.substring(startIndex, endIndex);
    }

    private static Path findRepositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(
                    current.resolve("database/migrations/V13__ai_integration.sql")
            )) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate the repository root");
    }
}
