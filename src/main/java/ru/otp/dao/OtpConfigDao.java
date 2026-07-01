package ru.otp.dao;

import ru.otp.db.ConnectionFactory;
import ru.otp.model.OtpConfig;

import java.sql.Connection;
import java.sql.SQLException;

public final class OtpConfigDao {
    private final ConnectionFactory connectionFactory;

    public OtpConfigDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public OtpConfig get() {
        String sql = "SELECT code_length, ttl_seconds FROM otp_config WHERE id = 1";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql);
             var rs = statement.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("OTP config row is missing");
            }
            return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_seconds"));
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load OTP config", e);
        }
    }

    public OtpConfig update(int codeLength, int ttlSeconds) {
        String sql = """
                INSERT INTO otp_config (id, code_length, ttl_seconds, updated_at)
                VALUES (1, ?, ?, NOW())
                ON CONFLICT (id) DO UPDATE SET
                    code_length = EXCLUDED.code_length,
                    ttl_seconds = EXCLUDED.ttl_seconds,
                    updated_at = NOW()
                RETURNING code_length, ttl_seconds
                """;
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, codeLength);
            statement.setInt(2, ttlSeconds);
            try (var rs = statement.executeQuery()) {
                rs.next();
                return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_seconds"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update OTP config", e);
        }
    }
}
