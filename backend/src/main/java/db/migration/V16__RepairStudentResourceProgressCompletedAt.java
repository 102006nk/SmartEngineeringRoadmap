package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class V16__RepairStudentResourceProgressCompletedAt
        extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        if (hasCompletedAtColumn(connection)) {
            return;
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    ALTER TABLE student_resource_progress
                    ADD COLUMN completed_at TIMESTAMP NULL
                    """);
        }
    }

    private boolean hasCompletedAtColumn(Connection connection)
            throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet columns = metadata.getColumns(
                connection.getCatalog(),
                null,
                null,
                null
        )) {
            while (columns.next()) {
                if ("student_resource_progress".equalsIgnoreCase(
                            columns.getString("TABLE_NAME"))
                        && "completed_at".equalsIgnoreCase(
                                columns.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
