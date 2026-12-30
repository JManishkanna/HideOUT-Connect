package com.hideout.connect.security;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.UserAccount;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey key;
    private final AppProperties.Jwt properties;

    public JwtService(AppProperties properties) {
        this.properties = properties.jwt();
        byte[] secret = properties.jwt().secret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(secret);
    }

    public String issue(UserAccount user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTtl())))
                .signWith(key)
                .compact();
    }

    public UUID parseUserId(String token) {
        try {
            return UUID.fromString(Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
                    .getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException exception) {
            return null;
        }
    }
}
