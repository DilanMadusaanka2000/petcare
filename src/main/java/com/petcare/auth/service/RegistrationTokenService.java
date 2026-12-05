package com.petcare.auth.service;

import lombok.RequiredArgsConstructor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationTokenService {

    private static final String TOKEN_KEY_PREFIX =
            "petcare:registration:token:";

    private static final DefaultRedisScript<String> CONSUME_TOKEN_SCRIPT =
            new DefaultRedisScript<>("""
                    local userId = redis.call('GET', KEYS[1])

                    if not userId then
                        return nil
                    end

                    redis.call('DEL', KEYS[1])

                    return userId
                    """, String.class);

    private static final long TOKEN_EXPIRY_SECONDS = 900;

    private final StringRedisTemplate redisTemplate;

    private final java.security.SecureRandom secureRandom =
            new java.security.SecureRandom();

    public String generateToken(UUID userId) {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(token);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        redisTemplate.opsForValue().set(
                redisKey,
                userId.toString(),
                java.time.Duration.ofSeconds(TOKEN_EXPIRY_SECONDS)
        );

        return token;
    }

    public UUID consumeToken(String token) {

        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Registration token is required"
            );
        }

        String tokenHash = hashToken(token);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        String userId = redisTemplate.execute(
                CONSUME_TOKEN_SCRIPT,
                List.of(redisKey)
        );

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Registration token is invalid, expired, or already used"
            );
        }

        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid registration data"
            );
        }
    }

    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to hash registration token",
                    exception
            );
        }
    }
}