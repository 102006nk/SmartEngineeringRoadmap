
package com.roadmap.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL = environment(
            "ROADMAP_DB_URL",
            environment("MYSQL_URL", "jdbc:mysql://localhost:3306/smart_engineering_roadmap"));
    private static final String USER = environment(
            "ROADMAP_DB_USERNAME", environment("MYSQL_USER", "roadmap_app"));
    private static final String PASSWORD = environment(
            "ROADMAP_DB_PASSWORD", environment("MYSQL_PASSWORD", ""));

    private static String environment(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
