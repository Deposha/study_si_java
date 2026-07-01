package ru.otp.api;

import com.sun.net.httpserver.HttpExchange;
import ru.otp.model.Role;
import ru.otp.model.User;
import ru.otp.service.AuthService;

import java.util.Locale;
import java.util.Map;

public final class AuthHandler {
    private final ApiSupport api;
    private final AuthService authService;

    public AuthHandler(ApiSupport api, AuthService authService) {
        this.api = api;
        this.authService = authService;
    }

    public void handle(HttpExchange exchange) throws java.io.IOException {
        api.handle(exchange, this::route);
    }

    private void route(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        if ("/api/auth/register".equals(path)) {
            register(exchange);
        } else if ("/api/auth/login".equals(path)) {
            login(exchange);
        } else {
            throw new ApiException(404, "Not found");
        }
    }

    private void register(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "POST");
        Map<String, Object> json = api.readJson(exchange);
        String roleValue = api.string(json, "role");
        Role role = roleValue == null || roleValue.isBlank()
                ? Role.USER
                : Role.valueOf(roleValue.toUpperCase(Locale.ROOT));
        User user = authService.register(
                api.string(json, "login"),
                api.string(json, "password"),
                role,
                api.string(json, "email"),
                api.string(json, "phone"),
                api.string(json, "telegramChatId")
        );
        api.sendJson(exchange, 201, Map.of("id", user.id(), "login", user.login(), "role", user.role()));
    }

    private void login(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "POST");
        Map<String, Object> json = api.readJson(exchange);
        String token = authService.login(api.string(json, "login"), api.string(json, "password"));
        api.sendJson(exchange, 200, Map.of("token", token, "tokenType", "Bearer"));
    }
}
