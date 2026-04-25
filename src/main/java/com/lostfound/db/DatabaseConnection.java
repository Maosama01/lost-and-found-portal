package com.lostfound.db;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton class that manages a single shared JDBC connection.
 * Credentials are loaded from src/main/resources/config/application.properties.
 * Thread-safe via synchronized getInstance().
 */
public class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    /** Private constructor — reads config and opens the connection. */
    private DatabaseConnection() throws SQLException {
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("config/application.properties")) {
            if (is == null) throw new SQLException("application.properties not found on classpath");
            Properties props = new Properties();
            props.load(is);
            String url      = props.getProperty("db.url");
            String username = props.getProperty("db.username");
            String password = props.getProperty("db.password");
            Class.forName(props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver"));
            this.connection = DriverManager.getConnection(url, username, password);
        } catch (Exception e) {
            throw new SQLException("DatabaseConnection init failed: " + e.getMessage(), e);
        }
    }

    /**
     * Returns the singleton instance. Creates a new connection if the current one is closed.
     * @return the DatabaseConnection instance
     * @throws SQLException if the connection cannot be established
     */
    public static synchronized DatabaseConnection getInstance() throws SQLException {
        if (instance == null || instance.connection.isClosed()) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Returns the underlying JDBC Connection object.
     * @return active JDBC Connection
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Closes the underlying JDBC connection.
     * @throws SQLException if closing fails
     */
    public void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}
