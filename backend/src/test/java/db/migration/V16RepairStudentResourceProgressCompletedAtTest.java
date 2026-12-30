package db.migration;

import com.smartengineering.backend.learningresource.dao.LearningResourceDAO;
import com.smartengineering.backend.learningresource.model.ResourceCompletionStatus;

import org.flywaydb.core.api.migration.Context;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class V16RepairStudentResourceProgressCompletedAtTest {

    @Test
    void repairsTheImportedProgressSchemaAndIsSafeToRerun() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL(
                "jdbc:h2:mem:progressrepair;MODE=MySQL;DB_CLOSE_DELAY=-1"
        );

        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE student_resource_progress (
                        progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
                        user_id INTEGER NOT NULL,
                        resource_id INTEGER NOT NULL,
                        is_bookmarked BOOLEAN DEFAULT FALSE,
                        completion_status VARCHAR(20) DEFAULT 'NOT_STARTED',
                        last_accessed TIMESTAMP,
                        CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id)
                    )
                    """);

            Context context = mock(Context.class);
            when(context.getConnection()).thenReturn(connection);
            V16__RepairStudentResourceProgressCompletedAt migration =
                    new V16__RepairStudentResourceProgressCompletedAt();

            migration.migrate(context);
            migration.migrate(context);

            LearningResourceDAO dao = new LearningResourceDAO(
                    new JdbcTemplate(dataSource)
            );
            assertNotNull(dao.saveProgress(
                    7,
                    11,
                    false,
                    ResourceCompletionStatus.NOT_STARTED
            ).lastAccessed());

            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet columns = metadata.getColumns(
                    connection.getCatalog(),
                    null,
                    null,
                    null
            )) {
                boolean found = false;
                while (columns.next()) {
                    if ("student_resource_progress".equalsIgnoreCase(
                                columns.getString("TABLE_NAME"))
                            && "completed_at".equalsIgnoreCase(
                                    columns.getString("COLUMN_NAME"))) {
                        found = true;
                        break;
                    }
                }
                assertTrue(found, "Migration should add the missing column.");
            }
        }
    }
}
