package com.example.coursesys.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * JWT 签发与校验工具（基于 jjwt 0.12.x）。
 */
@Component
public class JwtTokenProvider {

    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");

    private final SecretKey signingKey;
    private final long expireMinutes;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expire-minutes:240}") long expireMinutes) {
        this.signingKey = Keys.hmacShaKeyFor(sha256(secret));
        this.expireMinutes = expireMinutes;
    }

    public TokenResult generateToken(Long userId, String username, String role, String displayName) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expireMinutes * 60);

        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .claim("displayName", displayName)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        return new TokenResult(token, OffsetDateTime.ofInstant(expiresAt, SHANGHAI_ZONE));
    }

    public LoginUser parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Long userId = Long.parseLong(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            String displayName = claims.get("displayName", String.class);
            if (username == null || role == null) {
                return null;
            }
            return new LoginUser(userId, username, role, displayName);
        } catch (JwtException | IllegalArgumentException ex) {
            return null;
        }
    }

    private static byte[] sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    public record TokenResult(String token, OffsetDateTime expiresAt) {
    }
}
