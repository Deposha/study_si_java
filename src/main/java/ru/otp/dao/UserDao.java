package ru.otp.dao;

import ru.otp.db.ConnectionFactory;
import ru.otp.model.Role;
import ru.otp.model.User;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserDao {
    private final ConnectionFactory connectionFactory;

    public UserDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public User create(String login, String passwordHash, Role role, String email, String phone, String telegramChatId) {
        String sql = """
                INSERT INTO users (login, password_hash, role, email, phone, telegram_chat_id)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id, login, password_hash, role, email, phone, telegram_chat_id
                """;
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            statement.setString(2, passwordHash);
            statement.setString(3, role.name());
            statement.setString(4, email);
            statement.setString(5, phone);
            statement.setString(6, telegramChatId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return map(rs);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException("Login already exists");
            }
            throw new IllegalStateException("Failed to create user", e);
        }
    }

    public boolean adminExists() {
        String sql = "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN')";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getBoolean(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check admin", e);
        }
    }

    public Optional<User> findByLogin(String login) {
        String sql = "SELECT id, login, password_hash, role, email, phone, telegram_chat_id FROM users WHERE login = ?";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find user", e);
        }
    }

    public Optional<User> findById(long id) {
        String sql = "SELECT id, login, password_hash, role, email, phone, telegram_chat_id FROM users WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find user", e);
        }
    }

    public List<User> findNonAdmins() {
        String sql = """
                SELECT id, login, password_hash, role, email, phone, telegram_chat_id
                FROM users
                WHERE role <> 'ADMIN'
                ORDER BY id
                """;
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to list users", e);
        }
    }

    public boolean deleteNonAdmin(long id) {
        String sql = "DELETE FROM users WHERE id = ? AND role <> 'ADMIN'";
        try (Connection connection = connectionFactory.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete user", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("login"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("telegram_chat_id")
        );
    }
}
