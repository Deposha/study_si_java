package ru.otp.api;

import com.sun.net.httpserver.HttpExchange;
import ru.otp.service.OtpService;
import ru.otp.service.TokenService;

import java.util.Map;

public final class OtpHandler {
    private final ApiSupport api;
    private final OtpService otpService;

    public OtpHandler(ApiSupport api, OtpService otpService) {
        this.api = api;
        this.otpService = otpService;
    }

    public void handle(HttpExchange exchange) throws java.io.IOException {
        api.handle(exchange, this::route);
    }

    private void route(HttpExchange exchange) throws Exception {
        if ("/api/otp/generate".equals(exchange.getRequestURI().getPath())) {
            generate(exchange);
        } else if ("/api/otp/validate".equals(exchange.getRequestURI().getPath())) {
            validate(exchange);
        } else {
            throw new ApiException(404, "Not found");
        }
    }

    private void generate(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "POST");
        TokenService.AuthPrincipal principal = api.requireAuth(exchange);
        Map<String, Object> json = api.readJson(exchange);
        OtpService.OtpGenerationResult result = otpService.generate(
                principal.userId(),
                api.string(json, "operationId"),
                api.string(json, "channel")
        );
        api.sendJson(exchange, 201, Map.of(
                "otpId", result.otpId(),
                "operationId", result.operationId(),
                "channel", result.channel(),
                "expiresAt", result.expiresAt().toString()
        ));
    }

    private void validate(HttpExchange exchange) throws Exception {
        api.requireMethod(exchange, "POST");
        TokenService.AuthPrincipal principal = api.requireAuth(exchange);
        Map<String, Object> json = api.readJson(exchange);
        boolean valid = otpService.validate(
                principal.userId(),
                api.string(json, "operationId"),
                api.string(json, "code")
        );
        api.sendJson(exchange, 200, Map.of("valid", valid));
    }
}
