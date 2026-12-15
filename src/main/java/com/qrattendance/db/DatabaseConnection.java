package com.qrattendance.db;

import com.qrattendance.util.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Single place that opens JDBC connections. */
final class DatabaseConnection {
    private DatabaseConnection() {
    }

    static Connection open() throws SQLException {
        return DriverManager.getConnection(AppConfig.getDbJdbcUrl());
    }
}
