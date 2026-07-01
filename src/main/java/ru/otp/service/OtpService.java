package ru.otp.service;

import ru.otp.dao.OtpCodeDao;
import ru.otp.dao.OtpConfigDao;
import ru.otp.dao.UserDao;
import ru.otp.model.OtpCode;
import ru.otp.model.OtpConfig;
import ru.otp.model.User;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class OtpService {
    private final OtpCodeDao otpCodeDao;
    private final OtpConfigDao otpConfigDao;
    private final UserDao userDao;
    private final PasswordHasher hasher;
    private final Map<String, NotificationService> notificationServices;
    private final SecureRandom random = new SecureRandom();

    public OtpService(OtpCodeDao otpCodeDao, OtpConfigDao otpConfigDao, UserDao userDao,
                      PasswordHasher hasher, List<NotificationService> notificationServices) {
        this.otpCodeDao = otpCodeDao;
        this.otpConfigDao = otpConfigDao;
        this.userDao = userDao;
        this.hasher = hasher;
        this.notificationServices = notificationServices.stream()
                .collect(Collectors.toMap(NotificationService::channel, Function.identity()));
    }

    public OtpGenerationResult generate(long userId, String operationId, String channel) {
        if (operationId == null || operationId.isBlank()) {
            throw new IllegalArgumentException("operationId is required");
        }
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("channel is required");
        }
        User user = userDao.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        OtpConfig config = otpConfigDao.get();
        String code = generateCode(config.codeLength());
        OtpCode otp = otpCodeDao.create(userId, operationId, hasher.hash(code), Instant.now().plusSeconds(config.ttlSeconds()));
        NotificationService notification = notificationServices.get(channel.toUpperCase(Locale.ROOT));
        if (notification == null) {
            throw new IllegalArgumentException("Unsupported channel: " + channel);
        }
        notification.send(user, code);
        return new OtpGenerationResult(otp.id(), operationId, channel.toUpperCase(Locale.ROOT), otp.expiresAt());
    }

    public boolean validate(long userId, String operationId, String code) {
        OtpCode otp = otpCodeDao.findActive(userId, operationId)
                .orElseThrow(() -> new IllegalArgumentException("Active OTP code not found"));
        if (otp.expiresAt().isBefore(Instant.now())) {
            otpCodeDao.markExpired(otp.id());
            return false;
        }
        if (!hasher.matches(code, otp.codeHash())) {
            return false;
        }
        otpCodeDao.markUsed(otp.id());
        return true;
    }

    public int expireOutdated() {
        return otpCodeDao.expireOutdated();
    }

    private String generateCode(int length) {
        StringBuilder code = new StringBuilder(length);
        code.append(random.nextInt(9) + 1);
        for (int i = 1; i < length; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    public record OtpGenerationResult(long otpId, String operationId, String channel, Instant expiresAt) {
    }
}
