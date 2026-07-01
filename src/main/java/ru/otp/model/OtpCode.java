package ru.otp.model;

import java.time.Instant;

public record OtpCode(
        long id,
        long userId,
        String operationId,
        String codeHash,
        OtpStatus status,
        Instant expiresAt
) {
}
