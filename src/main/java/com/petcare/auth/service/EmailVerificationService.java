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
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private static final String OTP_KEY_PREFIX =
            "petcare:registration:otp:";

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

    private final EmailService emailService;

    private final UserRepository userRepository;

    private final RegistrationTokenService registrationTokenService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.otp.expiry-seconds}")
    private long otpExpirySeconds;

    @Value("${app.otp.max-attempts}")
    private long maxAttempts;

    @Value("${app.security.otp-hmac-secret}")
    private String otpHmacSecret;


    // Send initial OTP

    public void sendInitialOtp(User user) {

        String otp = generateOtp();

        String otpHash = generateOtpHash(otp);

        String redisKey = OTP_KEY_PREFIX + user.getId();

        Map<String, String> otpData = Map.of(
                "email", user.getEmail(),
                "otpHash", otpHash,
                "attempts", "0"
        );

        try {

            redisTemplate.opsForHash().putAll(redisKey, otpData);

            redisTemplate.expire(
                    redisKey,
                    Duration.ofSeconds(otpExpirySeconds)
            );

            emailService.sendVerificationOtp(user.getEmail(), otp);

        } catch (Exception exception) {

            try {
                redisTemplate.delete(redisKey);
            } catch (Exception ignored) {
                // Preserve the original exception.
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to send verification email. Check the SMTP configuration and try again.",
                    exception
            );
        }
    }


    // Verify OTP and issue registration token

    public String verifyEmail(String email, String otp) {

        String normalizedEmail = email.trim().toLowerCase();

        // Find user by email
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registration not found"
                ));

        // Check account status
        if (user.getStatus() != UserStatus.PENDING_VERIFICATION) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This registration cannot be verified"
            );
        }

        if (user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already verified"
            );
        }

        String redisKey = OTP_KEY_PREFIX + user.getId();

        // Generate hash of the submitted OTP
        String submittedOtpHash = generateOtpHash(otp);

        // Atomically check OTP and consume it in Redis
        Long result = redisTemplate.execute(
                VERIFY_OTP_SCRIPT,
                List.of(redisKey),
                submittedOtpHash,
                String.valueOf(maxAttempts)
        );

        if (result == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to verify OTP"
            );
        }

        // Interpret Redis script result
        if (result == -1L) {
            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "OTP has expired or does not exist. Please request a new OTP."
            );
        }

        if (result == 0L) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Incorrect OTP"
            );
        }

        if (result == -2L || result == -3L) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Maximum OTP verification attempts exceeded. Please request a new OTP."
            );
        }

        if (result != 1L) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected OTP verification result"
            );
        }

        // Mark email as verified in PostgreSQL
        user.setEmailVerified(true);

        userRepository.save(user);

        // Generate short-lived registration token
        return registrationTokenService.generateToken(user.getId());
    }


    // Generate six-digit OTP

    private String generateOtp() {

        int otpNumber = secureRandom.nextInt(1_000_000);

        return String.format("%06d", otpNumber);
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
