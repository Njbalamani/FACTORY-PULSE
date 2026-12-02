package com.factorypulse.security;

import com.factorypulse.common.config.AppProperties;
import com.factorypulse.common.exception.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private final SecretKey key;
    private final AppProperties properties;

    public JwtService(AppProperties properties) {
        this.properties = properties;
        String secret = properties.getSecurity().getJwtSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserDetails userDetails) {
        List<String> authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList();
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(properties.getSecurity().getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTokenSeconds())))
                .claim("type", "access")
                .claim("authorities", authorities)
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(UserDetails userDetails) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(properties.getSecurity().getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(refreshTokenSeconds())))
                .claim("type", "refresh")
                .signWith(key)
                .compact();
    }

    public String extractUsername(String token) {
        return parse(token, "access").getSubject();
    }

    public String extractRefreshUsername(String token) {
        return parse(token, "refresh").getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            Claims claims = parse(token, "access");
            return claims.getSubject().equals(userDetails.getUsername())
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parse(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).requireIssuer(properties.getSecurity().getIssuer())
                    .build().parseSignedClaims(token).getPayload();
            if (!expectedType.equals(claims.get("type", String.class))) {
                throw new BusinessException("Invalid token type", HttpStatus.UNAUTHORIZED);
            }
            return claims;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException("Invalid or expired token", HttpStatus.UNAUTHORIZED);
        }
    }

    public long accessTokenSeconds() {
        return properties.getSecurity().getAccessTokenMinutes() * 60;
    }

    public long refreshTokenSeconds() {
        return properties.getSecurity().getRefreshTokenDays() * 24 * 60 * 60;
    }
}
