package ru.otp.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseInitializer {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);
    private final ConnectionFactory connectionFactory;

    public DatabaseInitializer(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void initialize() {
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(readSchema());
            logger.info("Database schema is ready");
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Failed to initialize database", e);
        }
    }

    private String readSchema() throws IOException {
        try (var input = DatabaseInitializer.class.getClassLoader().getResourceAsStream("schema.sql")) {
            if (input == null) {
                throw new IOException("schema.sql not found");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
