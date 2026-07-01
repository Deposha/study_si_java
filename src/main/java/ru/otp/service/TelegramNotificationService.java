package ru.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otp.model.User;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class TelegramNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(TelegramNotificationService.class);
    private final boolean enabled;
    private final String botToken;
    private final String apiUrl;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public TelegramNotificationService() {
        Properties config = EmailNotificationService.loadConfig("telegram.properties");
        this.enabled = Boolean.parseBoolean(config.getProperty("telegram.enabled", "false"));
        this.botToken = config.getProperty("telegram.bot.token");
        this.apiUrl = config.getProperty("telegram.api.url");
    }

    @Override
    public String channel() {
        return "TELEGRAM";
    }

    @Override
    public void send(User user, String code) {
        if (!enabled) {
            logger.info("Telegram is disabled. OTP for {} is {}", user.login(), code);
            return;
        }
        if (user.telegramChatId() == null || user.telegramChatId().isBlank()) {
            throw new IllegalArgumentException("User has no Telegram chat id");
        }
        String text = "%s, your confirmation code is: %s".formatted(user.login(), code);
        String url = apiUrl.formatted(botToken)
                + "?chat_id=" + url(user.telegramChatId())
                + "&text=" + url(text);
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Telegram API returned " + response.statusCode() + ": " + response.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to send Telegram message", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Telegram request interrupted", e);
        }
    }

    private String url(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
