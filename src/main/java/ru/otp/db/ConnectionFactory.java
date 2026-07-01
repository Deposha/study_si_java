package ru.otp.db;

import ru.otp.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConnectionFactory {
    private final String url;
    private final String user;
    private final String password;

    public ConnectionFactory(AppConfig config) {
        this.url = config.get("db.url");
        this.user = config.get("db.user");
        this.password = config.get("db.password");
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
