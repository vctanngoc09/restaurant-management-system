package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import vn.edu.ut.resto.model.AuthSession;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {
    @EntityGraph(attributePaths = {"user", "user.roles"})
    Optional<AuthSession> findByIdAndAccessIdAndRevokedAtIsNullAndExpiresAtAfter(
            UUID id, UUID accessId, Instant now);

    boolean existsByIdAndAccessIdAndRevokedAtIsNullAndExpiresAtAfter(UUID id, UUID accessId, Instant now);

    // Serialize competing refreshes. Only the request holding the current hash can rotate it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthSession> findByRefreshHash(String hash);

    List<AuthSession> findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(Long userId, Instant now);

    @Modifying
    @Query("""
            update AuthSession s set s.revokedAt = :now, s.revokedReason = :reason
            where s.user.id = :userId and s.revokedAt is null and s.expiresAt > :now
            """)
    int revokeAll(Long userId, Instant now, String reason);

    @Modifying
    @Query("""
            update AuthSession s set s.revokedAt = :now, s.revokedReason = 'LOGOUT'
            where s.id = :id and s.user.id = :userId and s.revokedAt is null and s.expiresAt > :now
            """)
    int revoke(UUID id, Long userId, Instant now);

    @Modifying
    @Query("delete from AuthSession s where s.expiresAt <= :now")
    int deleteExpired(Instant now);
}
