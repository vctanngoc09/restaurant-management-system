package vn.edu.ut.resto.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.ut.resto.exception.InvalidSessionException;
import vn.edu.ut.resto.model.AuthSession;

import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtUtils {
    private final Key key;
    private final JwtParser parser;
    private final long accessMillis;

    public JwtUtils(@Value("${app.jwtSecret}") String secret,
                    @Value("${app.jwtExpirationMs}") long accessMillis) {
        if (secret.isBlank()) {
            log.warn("JWT_SECRET chưa được đặt. Khóa tạm chỉ dùng cho tiến trình hiện tại.");
            key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        } else {
            key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        }
        parser = Jwts.parserBuilder().setSigningKey(key).require("type", "access").build();
        this.accessMillis = accessMillis;
    }

    public record Access(UUID sessionId, UUID accessId, Long userId, Instant expiry) {}
    public record Issued(String token, Instant expiry) {}

    public Issued issue(AuthSession session, Instant now) {
        Instant expiry = now.plusMillis(accessMillis);
        if (expiry.isAfter(session.getExpiresAt())) expiry = session.getExpiresAt();
        expiry = expiry.truncatedTo(ChronoUnit.SECONDS);
        String jwt = Jwts.builder()
                .setSubject(session.getUser().getId().toString())
                .setId(session.getAccessId().toString())
                .claim("sid", session.getId().toString())
                .claim("type", "access")
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
        return new Issued(jwt, expiry);
    }

    public Access parse(String token) {
        try {
            Jws<Claims> signed = parser.parseClaimsJws(token);
            Claims claims = signed.getBody();
            String sid = claims.get("sid", String.class);
            if (!"HS256".equals(signed.getHeader().getAlgorithm()) || sid == null ||
                    claims.getId() == null || claims.getExpiration() == null ||
                    !claims.getExpiration().after(new Date())) {
                throw new InvalidSessionException();
            }
            return new Access(UUID.fromString(sid), UUID.fromString(claims.getId()),
                    Long.valueOf(claims.getSubject()), claims.getExpiration().toInstant());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new InvalidSessionException();
        }
    }
}
