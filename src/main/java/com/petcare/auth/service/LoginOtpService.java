package com.petcare.auth.service;

import com.petcare.notification.email.EmailService;
import com.petcare.user.model.User;
import com.petcare.user.model.UserStatus;
import com.petcare.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
@RequiredArgsConstructor
public class LoginOtpService {

    private static final String OTP_KEY_PREFIX =
            "petcare:login:otp:";

    private static final String COOLDOWN_KEY_PREFIX =
            "petcare:login:otp-cooldown:";

    private static final DefaultRedisScript<Long> VERIFY_OTP_SCRIPT =
            new DefaultRedisScript<>("""
                    local storedHash = redis.call('HGET', KEYS[1], 'otpHash')

                    if not storedHash then
                        return -1
                    end

                    local attempts = tonumber(
                        redis.call('HGET', KEYS[1], 'attempts') or '0'
                    )

                    local maxAttempts = tonumber(ARGV[2])

                    if attempts >= maxAttempts then
                        redis.call('DEL', KEYS[1])
                        return -3
                    end

                    attempts = attempts + 1

                    redis.call('HSET', KEYS[1], 'attempts', attempts)

                    if storedHash ~= ARGV[1] then

                        if attempts >= maxAttempts then
                            redis.call('DEL', KEYS[1])
                            return -2
                        end

                        return 0
                    end

                    redis.call('DEL', KEYS[1])

                    return 1
                    """, Long.class);

    private final StringRedisTemplate redisTemplate;

    private final UserRepository userRepository;

    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.login-otp.expiry-seconds}")
    private long otpExpirySeconds;

    @Value("${app.login-otp.max-attempts}")
    private long maxAttempts;

    @Value("${app.login-otp.resend-cooldown-seconds}")
    private long resendCooldownSeconds;

    @Value("${app.security.otp-hmac-secret}")
    private String otpHmacSecret;


    // STEP 1: Request login OTP

    public void requestLoginOtp(String email) {

        String normalizedEmail = email.trim().toLowerCase();

        Optional<User> optionalUser =
                userRepository.findByEmailIgnoreCase(normalizedEmail);

        // Use a generic response to avoid exposing account existence.
        if (optionalUser.isEmpty()) {
            return;
        }

        User user = optionalUser.get();

        if (user.getStatus() != UserStatus.ACTIVE
                || !user.isEmailVerified()) {
            return;
        }

        String otpKey = OTP_KEY_PREFIX + user.getId();

        String cooldownKey =
                COOLDOWN_KEY_PREFIX + user.getId();

        // Prevent repeated OTP requests
        Boolean cooldownCreated =
                redisTemplate.opsForValue().setIfAbsent(
                        cooldownKey,
                        "1",
                        Duration.ofSeconds(resendCooldownSeconds)
                );

        if (!Boolean.TRUE.equals(cooldownCreated)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another OTP"
            );
        }

        String otp = generateOtp();

        String otpHash = generateOtpHash(otp);

        Map<String, String> otpData = Map.of(
                "email", normalizedEmail,
                "otpHash", otpHash,
                "attempts", "0"
        );

        try {

            redisTemplate.opsForHash().putAll(otpKey, otpData);

            redisTemplate.expire(
                    otpKey,
                    Duration.ofSeconds(otpExpirySeconds)
            );

            emailService.sendVerificationOtp(normalizedEmail, otp);

        } catch (Exception exception) {

            try {
                redisTemplate.delete(otpKey);
                redisTemplate.delete(cooldownKey);
            } catch (Exception ignored) {
                // Preserve the original exception.
            }

            throw new IllegalStateException(
                    "Unable to send login OTP",
                    exception
            );
        }
    }


    // STEP 2: Verify login OTP

    public User verifyLoginOtp(String email, String otp) {

        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid or expired OTP"
                ));

        if (user.getStatus() != UserStatus.ACTIVE
                || !user.isEmailVerified()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or expired OTP"
            );
        }

        String redisKey = OTP_KEY_PREFIX + user.getId();

        String submittedHash = generateOtpHash(otp);

        Long result = redisTemplate.execute(
                VERIFY_OTP_SCRIPT,
                List.of(redisKey),
                submittedHash,
                String.valueOf(maxAttempts)
        );

        if (result == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to verify OTP"
            );
        }

        if (result == -1L || result == 0L) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or expired OTP"
            );
        }

        if (result == -2L || result == -3L) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Maximum OTP attempts exceeded. Request a new OTP."
            );
        }

        if (result != 1L) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected OTP verification result"
            );
        }

        return user;
    }


    // Generate six-digit OTP

    private String generateOtp() {

        int number = secureRandom.nextInt(1_000_000);

        return String.format("%06d", number);
    }


    // Generate HMAC-SHA256 hash

    private String generateOtpHash(String otp) {

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    otpHmacSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    otp.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hash);

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException(
                    "Unable to generate OTP hash",
                    exception
            );
        }
    }
}