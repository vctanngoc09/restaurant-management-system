package vn.edu.ut.resto.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_sessions", indexes = {
        @Index(name = "idx_auth_session_user", columnList = "user_id"),
        @Index(name = "idx_auth_session_expiry", columnList = "expires_at")
})
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class AuthSession {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 64)
    private String refreshHash;

    @Column(nullable = false)
    private UUID accessId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant rotatedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean rememberMe;

    @Column(length = 256)
    private String device;

    private Instant revokedAt;
    private String revokedReason;

    public AuthSession(User user, Instant now, Instant expiresAt, boolean rememberMe, String device, String hash) {
        this.user = user;
        this.createdAt = now;
        this.expiresAt = expiresAt;
        this.rememberMe = rememberMe;
        this.device = device == null ? null : device.substring(0, Math.min(device.length(), 256));
        rotate(hash, now);
    }

    public void rotate(String hash, Instant now) {
        refreshHash = hash;
        accessId = UUID.randomUUID();
        rotatedAt = now;
    }

    public boolean activeAt(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }
}
