package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Creates JDBC connections using environment variables or local defaults. */
public final class DatabaseConnection {
    private static final String URL = valueOrDefault(
            "BANK_DB_URL", "jdbc:mysql://localhost:3306/bank_db");
    private static final String USER = valueOrDefault("BANK_DB_USER", "root");
    private static final String PASSWORD = valueOrDefault("BANK_DB_PASSWORD", "password");

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String valueOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
