package com.petcare.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.access-token-expiry-seconds}")
    private long accessTokenExpirySeconds;


    // Generate JWT access token

    public String generateAccessToken(UUID userId, String email) {

        Instant now = Instant.now();

        Instant expiry = now.plusSeconds(accessTokenExpirySeconds);

        return Jwts.builder()

                .subject(userId.toString())

                .claim("email", email)

                .claim("tokenType", "access")

                .issuedAt(Date.from(now))

                .expiration(Date.from(expiry))

                .signWith(getSigningKey())

                .compact();
    }


    // Get user ID from JWT

    public UUID extractUserId(String token) {

        Claims claims = extractAllClaims(token);

        return UUID.fromString(claims.getSubject());
    }


    // Validate JWT and read its claims

    public Claims extractAllClaims(String token) {

        return Jwts.parser()

                .verifyWith(getSigningKey())

                .build()

                .parseSignedClaims(token)

                .getPayload();
    }


    // Create signing key

    private SecretKey getSigningKey() {

        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);

        return Keys.hmacShaKeyFor(keyBytes);
    }


    public long getAccessTokenExpirySeconds() {

        return accessTokenExpirySeconds;
    }
}