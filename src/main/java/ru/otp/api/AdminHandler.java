package ru.otp.api;

import com.sun.net.httpserver.HttpExchange;
import ru.otp.dao.OtpConfigDao;
import ru.otp.dao.UserDao;
import ru.otp.model.OtpConfig;
import ru.otp.model.Role;
import ru.otp.model.User;

import java.util.List;
import java.util.Map;

public final class AdminHandler {
    private final ApiSupport api;
    private final OtpConfigDao otpConfigDao;
    private final UserDao userDao;

    public AdminHandler(ApiSupport api, OtpConfigDao otpConfigDao, UserDao userDao) {
        this.api = api;
        this.otpConfigDao = otpConfigDao;
        this.userDao = userDao;
    }

    public void handle(HttpExchange exchange) throws java.io.IOException {
        api.handle(exchange, this::route);
    }

    private void route(HttpExchange exchange) throws Exception {
        api.requireRole(exchange, Role.ADMIN);
        String path = exchange.getRequestURI().getPath();
        if ("/api/admin/otp-config".equals(path) && exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            OtpConfig config = otpConfigDao.get();
            api.sendJson(exchange, 200, Map.of("codeLength", config.codeLength(), "ttlSeconds", config.ttlSeconds()));
            return;
        }
        if ("/api/admin/otp-config".equals(path) && exchange.getRequestMethod().equalsIgnoreCase("PUT")) {
            updateConfig(exchange);
            return;
        }
        if ("/api/admin/users".equals(path)) {
            listUsers(exchange);
            return;
        }
        if (path.startsWith("/api/admin/users/")) {
            deleteUser(exchange);
            return;
        }
        throw new ApiException(404, "Not found");
    }

    private void updateConfig(HttpExchange exchange) throws Exception {
        Map<String, Object> json = api.readJson(exchange);
        int codeLength = api.integer(json, "codeLength");
        int ttlSeconds = api.integer(json, "ttlSeconds");
        if (codeLength < 4 || codeLength > 12 || ttlSeconds < 30) {
            throw new IllegalArgumentException("codeLength must be 4..12 and ttlSeconds must be at least 30");
        }
        OtpConfig config = otpConfigDao.update(codeLength, ttlSeconds);
        api.sendJson(exchange, 200, Map.of("codeLength", config.codeLength(), "ttlSeconds", config.ttlSeconds()));
    }

    private void listUsers(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "GET");
        List<Map<String, Object>> users = userDao.findNonAdmins().stream()
                .map(this::publicUser)
                .toList();
        api.sendJson(exchange, 200, Map.of("users", users));
    }

    private void deleteUser(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "DELETE");
        String idPart = api.pathAfter(exchange, "/api/admin/users/");
        boolean deleted = userDao.deleteNonAdmin(Long.parseLong(idPart));
        if (!deleted) {
            throw new ApiException(404, "User not found");
        }
        api.sendNoContent(exchange);
    }

    private Map<String, Object> publicUser(User user) {
        return Map.of(
                "id", user.id(),
                "login", user.login(),
                "role", user.role(),
                "email", nullable(user.email()),
                "phone", nullable(user.phone()),
                "telegramChatId", nullable(user.telegramChatId())
        );
    }

    private String nullable(String value) {
        return value == null ? "" : value;
    }
}
