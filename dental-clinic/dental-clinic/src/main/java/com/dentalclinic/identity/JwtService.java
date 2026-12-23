package com.dentalclinic.identity;

import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/** Issues and checks access tokens. They carry only an id and a role: a JWT is readable by anyone who holds it. */
@Slf4j
@Service
public class JwtService {

    private static final String ROLE = "role";

    private final SecretKey key;
    private final Duration lifetime;
    private final Clock clock;

    JwtService(IdentityProperties properties, Clock clock) {
        this.key = key(properties.jwtSecret());
        this.lifetime = properties.accessTokenLifetime();
        this.clock = clock;
    }

    public String issue(AuthenticatedUser user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(user.id().toString())
                .claim(ROLE, user.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Empty if the token is expired, forged or malformed. */
    Optional<AuthenticatedUser> verify(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).clock(() -> Date.from(clock.instant())).build()
                    .parseSignedClaims(token).getPayload();
            return Optional.of(new AuthenticatedUser(
                    Long.valueOf(claims.getSubject()), Role.valueOf(claims.get(ROLE, String.class))));
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static SecretKey key(String secret) {
        if (secret.isBlank()) {
            log.warn("JWT_SECRET is not set: using a random key, so access tokens will not survive a restart");
            return Jwts.SIG.HS256.key().build();
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must have at least 32 bytes");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
