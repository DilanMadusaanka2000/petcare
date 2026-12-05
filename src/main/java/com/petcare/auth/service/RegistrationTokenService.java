package com.petcare.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationTokenService {

    private static final String TOKEN_KEY_PREFIX =
            "petcare:registration:token:";

    private static final long TOKEN_EXPIRY_SECONDS = 900;

    private final StringRedisTemplate redisTemplate;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateToken(UUID userId) {

        // Generate 32 random bytes (256 bits)
        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        // Convert bytes into a URL-safe string
        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        // Hash the token before storing it
        String tokenHash = hashToken(token);

        String redisKey = TOKEN_KEY_PREFIX + tokenHash;

        // Store user ID against the token hash
        redisTemplate.opsForValue().set(
                redisKey,
                userId.toString(),
                Duration.ofSeconds(TOKEN_EXPIRY_SECONDS)
        );

        // Return original token to the client
        return token;
    }

    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to generate registration token",
                    exception
            );
        }
    }

    public long getTokenExpirySeconds() {
        return TOKEN_EXPIRY_SECONDS;
    }
}