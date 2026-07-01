package ru.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otp.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

public final class FileNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(FileNotificationService.class);
    private final Path file = Path.of("otp-codes.txt");

    @Override
    public String channel() {
        return "FILE";
    }

    @Override
    public void send(User user, String code) {
        String line = "%s user=%s code=%s%n".formatted(Instant.now(), user.login(), code);
        try {
            Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            logger.info("OTP code saved to {}", file.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save OTP code to file", e);
        }
    }
}
