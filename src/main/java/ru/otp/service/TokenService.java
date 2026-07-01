package ru.otp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.otp.model.Role;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

public final class TokenService {
    private final ObjectMapper mapper = new ObjectMapper();
    private final byte[] secret;
    private final long ttlSeconds;

    public TokenService(String secret, long ttlMinutes) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlMinutes * 60;
    }

    public String issue(long userId, Role role) {
        try {
            String header = base64Url(mapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = base64Url(mapper.writeValueAsBytes(Map.of(
                    "sub", userId,
                    "role", role.name(),
                    "exp", Instant.now().getEpochSecond() + ttlSeconds
            )));
            String unsigned = header + "." + payload;
            return unsigned + "." + base64Url(hmac(unsigned));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to issue token", e);
        }
    }

    public Optional<AuthPrincipal> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            String unsigned = parts[0] + "." + parts[1];
            if (!base64Url(hmac(unsigned)).equals(parts[2])) {
                return Optional.empty();
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = mapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            long expiresAt = ((Number) payload.get("exp")).longValue();
            if (expiresAt < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            long userId = ((Number) payload.get("sub")).longValue();
            Role role = Role.valueOf((String) payload.get("role"));
            return Optional.of(new AuthPrincipal(userId, role));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private byte[] hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign token", e);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record AuthPrincipal(long userId, Role role) {
    }
}
