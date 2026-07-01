package ru.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class OtpExpirationJob {
    private static final Logger logger = LoggerFactory.getLogger(OtpExpirationJob.class);
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final OtpService otpService;
    private final long intervalSeconds;

    public OtpExpirationJob(OtpService otpService, long intervalSeconds) {
        this.otpService = otpService;
        this.intervalSeconds = intervalSeconds;
    }

    public void start() {
        executor.scheduleAtFixedRate(() -> {
            try {
                int expired = otpService.expireOutdated();
                if (expired > 0) {
                    logger.info("Expired {} OTP codes", expired);
                }
            } catch (Exception e) {
                logger.error("Failed to expire OTP codes", e);
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }
}
