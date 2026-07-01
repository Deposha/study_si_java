package ru.otp.model;

public record User(
        long id,
        String login,
        String passwordHash,
        Role role,
        String email,
        String phone,
        String telegramChatId
) {
}
