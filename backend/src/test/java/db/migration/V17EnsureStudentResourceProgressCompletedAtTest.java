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

class V17EnsureStudentResourceProgressCompletedAtTest {

    @Test
    void repairsMissingColumnAndAllowsProgressWrites() throws Exception {
        JdbcDataSource dataSource = createDataSource("progressrepairv17");
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute(progressTableSql(false));

            runMigration(connection);

            LearningResourceDAO dao = new LearningResourceDAO(
                    new JdbcTemplate(dataSource)
            );
            assertNotNull(dao.saveProgress(
                    7,
                    11,
                    false,
                    ResourceCompletionStatus.NOT_STARTED
            ).lastAccessed());
            assertCompletedAtColumnExists(connection);
        }
    }

    @Test
    void leavesAnExistingColumnIntact() throws Exception {
        JdbcDataSource dataSource = createDataSource("existingprogressv17");
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute(progressTableSql(true));
            statement.execute("""
                    INSERT INTO student_resource_progress
                        (user_id, resource_id, completed_at)
                    VALUES (7, 11, CURRENT_TIMESTAMP)
                    """);

            runMigration(connection);

            assertCompletedAtColumnExists(connection);
            assertTrue(statement.executeQuery("""
                    SELECT completed_at
                    FROM student_resource_progress
                    WHERE user_id = 7 AND resource_id = 11
                    """).next());
        }
    }

    private JdbcDataSource createDataSource(String databaseName) {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1"
        );
        return dataSource;
    }

    private String progressTableSql(boolean includeCompletedAt) {
        return """
                CREATE TABLE student_resource_progress (
                    progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    resource_id INTEGER NOT NULL,
                    is_bookmarked BOOLEAN DEFAULT FALSE,
                    completion_status VARCHAR(20) DEFAULT 'NOT_STARTED',
                    last_accessed TIMESTAMP
                """ + (includeCompletedAt ? ", completed_at TIMESTAMP" : "")
                + ", CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id))";
    }

    private void runMigration(Connection connection) throws Exception {
        Context context = mock(Context.class);
        when(context.getConnection()).thenReturn(connection);
        new V17__EnsureStudentResourceProgressCompletedAt().migrate(context);
    }

    private void assertCompletedAtColumnExists(Connection connection)
            throws Exception {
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
            assertTrue(found, "The target progress column must exist.");
        }
    }
}
