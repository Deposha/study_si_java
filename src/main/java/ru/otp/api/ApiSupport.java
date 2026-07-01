package ru.otp.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import ru.otp.model.Role;
import ru.otp.service.TokenService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

public final class ApiSupport {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final TokenService tokenService;

    public ApiSupport(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    public Map<String, Object> readJson(HttpExchange exchange) throws IOException {
        if (exchange.getRequestBody() == null) {
            return Map.of();
        }
        return mapper.readValue(exchange.getRequestBody(), MAP_TYPE);
    }

    public void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    public void sendNoContent(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    public void requireMethod(HttpExchange exchange, String method) {
        if (!exchange.getRequestMethod().equalsIgnoreCase(method)) {
            throw new ApiException(405, "Method not allowed");
        }
    }

    public TokenService.AuthPrincipal requireAuth(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ApiException(401, "Bearer token is required");
        }
        Optional<TokenService.AuthPrincipal> principal = tokenService.verify(header.substring("Bearer ".length()));
        return principal.orElseThrow(() -> new ApiException(401, "Invalid or expired token"));
    }

    public TokenService.AuthPrincipal requireRole(HttpExchange exchange, Role role) {
        TokenService.AuthPrincipal principal = requireAuth(exchange);
        if (principal.role() != role) {
            throw new ApiException(403, "Forbidden");
        }
        return principal;
    }

    public String string(Map<String, Object> json, String key) {
        Object value = json.get(key);
        return value == null ? null : String.valueOf(value);
    }

    public int integer(Map<String, Object> json, String key) {
        Object value = json.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }

    public void handle(HttpExchange exchange, ThrowingHandler handler) throws IOException {
        try {
            handler.handle(exchange);
        } catch (ApiException e) {
            sendJson(exchange, e.status(), Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, Map.of("error", e.getMessage()));
        }
    }

    public String pathAfter(HttpExchange exchange, String prefix) {
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(prefix)) {
            return "";
        }
        return path.substring(prefix.length());
    }

    public String bodyText(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    @FunctionalInterface
    public interface ThrowingHandler {
        void handle(HttpExchange exchange) throws Exception;
    }
}
