
package com.petcare.auth.security;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final String TOKEN_KEY_PREFIX =
            "petcare:refresh:token:";

    private static final DefaultRedisScript<String> ROTATE_SCRIPT =
            new DefaultRedisScript<>("""
                    local storedUserId = redis.call('GET', KEYS[1])

                    if not storedUserId then
                        return nil
                    end

                    if storedUserId ~= ARGV[1] then
                        return nil
                    end

                    redis.call('DEL', KEYS[1])

                    redis.call(
                        'SET',
                        KEYS[2],
                        storedUserId,
                        'EX',
                        ARGV[2]
                    )

                    return storedUserId
                    """, String.class);

    private final StringRedisTemplate redisTemplate;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.jwt.refresh-token-expiry-seconds}")
    private long refreshTokenExpirySeconds;


    // Generate and store a new refresh token

    public String createRefreshToken(UUID userId) {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        String refreshToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(refreshToken);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        redisTemplate.opsForValue().set(
                redisKey,
                userId.toString(),
                Duration.ofSeconds(refreshTokenExpirySeconds)
        );

        return refreshToken;
    }


    // Find the user associated with a refresh token

    public UUID findUserId(String refreshToken) {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is required"
            );
        }

        String tokenHash = hashToken(refreshToken);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        String userId = redisTemplate.opsForValue().get(redisKey);

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is invalid or expired"
            );
        }

        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid refresh token data"
            );
        }
    }


    // Rotate old refresh token and create a new one

    public String rotateRefreshToken(
            String oldRefreshToken,
            UUID userId
    ) {

        String oldHash = hashToken(oldRefreshToken);

        String newRefreshToken = generateToken();

        String newHash = hashToken(newRefreshToken);

        String oldRedisKey = TOKEN_KEY_PREFIX + oldHash;

        String newRedisKey = TOKEN_KEY_PREFIX + newHash;

        String result = redisTemplate.execute(
                ROTATE_SCRIPT,
                List.of(oldRedisKey, newRedisKey),
                userId.toString(),
                String.valueOf(refreshTokenExpirySeconds)
        );

        if (result == null || !result.equals(userId.toString())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is invalid, expired, or already used"
            );
        }

        return newRefreshToken;
    }


    // Revoke refresh token during logout

    public void revokeRefreshToken(String refreshToken) {

        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(refreshToken);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        redisTemplate.delete(redisKey);
    }


    private String generateToken() {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }


    // Hash token using SHA-256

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
                    "Unable to hash refresh token",
                    exception
            );
        }
    }


    public long getRefreshTokenExpirySeconds() {
        return refreshTokenExpirySeconds;
    }
}
