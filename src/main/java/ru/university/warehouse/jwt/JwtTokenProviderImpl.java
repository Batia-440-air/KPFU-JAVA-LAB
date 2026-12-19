package ru.university.warehouse.jwt;

import java.security.Key;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;

@Service
public class JwtTokenProviderImpl implements JwtTokenProvider {
    private final Key key;
    private final JwtParser parser;

    public JwtTokenProviderImpl(@Value("${app.jwt.secret}") String secret) {
        key = secret.isBlank() ? Keys.secretKeyFor(SignatureAlgorithm.HS256)
                : Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
        parser = Jwts.parserBuilder().setSigningKey(key).build();
    }

    @Override
    public Token issue(TokenType type, long lifetimeSeconds, User user) {
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(lifetimeSeconds);
        String value = Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setSubject(user.getUsername())
                .claim("accountId", user.getId())
                .claim("kind", type.name())
                .claim("sessionKey", user.getSessionKey())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expires))
                .signWith(key, SignatureAlgorithm.HS256).compact();
        return new Token(type, value, LocalDateTime.ofInstant(expires, ZoneOffset.UTC), false, user);
    }

    @Override
    public Optional<JwtIdentity> read(String value, TokenType type) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = parser.parseClaimsJws(value).getBody();
            Long accountId = claims.get("accountId", Long.class);
            String sessionKey = claims.get("sessionKey", String.class);
            String username = claims.getSubject();
            if (accountId == null || sessionKey == null || username == null
                    || claims.getExpiration() == null || !type.name().equals(claims.get("kind"))) {
                return Optional.empty();
            }
            return Optional.of(new JwtIdentity(accountId, username, sessionKey));
        } catch (JwtException | IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}
