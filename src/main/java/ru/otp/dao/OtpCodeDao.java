package ru.otp.dao;

import ru.otp.db.ConnectionFactory;
import ru.otp.model.OtpCode;
import ru.otp.model.OtpStatus;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

public final class OtpCodeDao {
    private final ConnectionFactory connectionFactory;

    public OtpCodeDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public OtpCode create(long userId, String operationId, String codeHash, Instant expiresAt) {
        String sql = """
                INSERT INTO otp_codes (user_id, operation_id, code_hash, status, expires_at)
                VALUES (?, ?, ?, 'ACTIVE', ?)
                RETURNING id, user_id, operation_id, code_hash, status, expires_at
                """;
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            statement.setString(3, codeHash);
            statement.setTimestamp(4, Timestamp.from(expiresAt));
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return map(rs);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to create OTP", e);
        }
    }

    public Optional<OtpCode> findActive(long userId, String operationId) {
        String sql = """
                SELECT id, user_id, operation_id, code_hash, status, expires_at
                FROM otp_codes
                WHERE user_id = ? AND operation_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC
                LIMIT 1
                """;
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find OTP", e);
        }
    }

    public void markUsed(long id) {
        updateStatus(id, OtpStatus.USED);
    }

    public void markExpired(long id) {
        updateStatus(id, OtpStatus.EXPIRED);
    }

    public int expireOutdated() {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at <= NOW()";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to expire OTP codes", e);
        }
    }

    private void updateStatus(long id, OtpStatus status) {
        String usedAt = status == OtpStatus.USED ? ", used_at = NOW()" : "";
        String sql = "UPDATE otp_codes SET status = ?" + usedAt + " WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update OTP status", e);
        }
    }

    private OtpCode map(ResultSet rs) throws SQLException {
        return new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                rs.getString("code_hash"),
                OtpStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("expires_at").toInstant()
        );
    }
}
