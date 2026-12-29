package vn.edu.ut.resto.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.request.LoginRequest;
import vn.edu.ut.resto.dto.response.JwtResponse;
import vn.edu.ut.resto.exception.*;
import vn.edu.ut.resto.mapper.UserMapper;
import vn.edu.ut.resto.model.AuthSession;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EUserStatus;
import vn.edu.ut.resto.repository.AuthSessionRepository;
import vn.edu.ut.resto.repository.UserRepository;
import vn.edu.ut.resto.security.jwt.JwtUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private final UserRepository users;
    private final AuthSessionRepository sessions;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwt;
    private final UserMapper mapper;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.auth.session-ttl}") private Duration sessionTtl;
    @Value("${app.auth.remember-ttl}") private Duration rememberTtl;
    @Value("${app.auth.max-attempts}") private int maxAttempts;
    @Value("${app.auth.lock-duration}") private Duration baseLock;
    @Value("${app.auth.max-lock-duration}") private Duration maxLock;

    // Internal only. The refresh credential goes into Set-Cookie, never into the JSON DTO.
    public record IssuedSession(JwtResponse body, String refreshToken, boolean rememberMe) {}
    public record SessionInfo(UUID id, String device, Instant createdAt, Instant rotatedAt,
                              Instant expiresAt, boolean current) {}

    @Transactional(noRollbackFor = {BadCredentialsException.class, LoginThrottledException.class})
    public IssuedSession login(LoginRequest request, String device) {
        User user = users.lockByUsername(request.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (user.getStatus() != EUserStatus.ACTIVE) throw new DisabledException("Tài khoản bị vô hiệu hóa.");
        checkLock(user);
        try {
            authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    request.getUsername(), request.getPassword()));
        } catch (BadCredentialsException ex) {
            failedAttempt(user);
            throw ex;
        }
        user.resetLoginAttempts();
        user.setLastLoginAt(Instant.now());
        return open(user, request.isRememberMe(), device);
    }

    private void checkLock(User user) {
        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new LoginThrottledException(now, user.getLockedUntil());
        }
    }

    private void failedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= maxAttempts) {
            Duration delay = baseLock.multipliedBy(1L << Math.min(attempts - maxAttempts, 20));
            Instant now = Instant.now();
            user.setLockedUntil(now.plus(delay.compareTo(maxLock) > 0 ? maxLock : delay));
            throw new LoginThrottledException(now, user.getLockedUntil());
        }
    }

    private IssuedSession open(User user, boolean remember, String device) {
        Instant now = Instant.now();
        Instant expires = now.plus(remember ? rememberTtl : sessionTtl).truncatedTo(ChronoUnit.SECONDS);
        String token = randomToken();
        AuthSession session = sessions.save(new AuthSession(user, now, expires, remember, device, hash(token)));
        return issue(session, token, now);
    }

    private IssuedSession issue(AuthSession session, String token, Instant now) {
        JwtUtils.Issued access = jwt.issue(session, now);
        JwtResponse body = new JwtResponse(access.token(), mapper.toResponse(session.getUser()),
                access.expiry(), session.getExpiresAt());
        return new IssuedSession(body, token, session.isRememberMe());
    }

    public IssuedSession refresh(String token) {
        AuthSession session = lockedSession(token);
        Instant now = Instant.now();
        if (!session.getExpiresAt().isAfter(now.plusSeconds(1)) ||
                session.getUser().getStatus() != EUserStatus.ACTIVE) {
            throw new InvalidSessionException();
        }
        String replacement = randomToken();
        session.rotate(hash(replacement), now);
        return issue(session, replacement, now);
    }

    private AuthSession lockedSession(String token) {
        if (token == null || token.length() != 43) throw new InvalidSessionException();
        String digest = hash(token);
        return sessions.findByRefreshHash(digest)
                .filter(s -> digest.equals(s.getRefreshHash()) && s.activeAt(Instant.now()))
                .orElseThrow(InvalidSessionException::new);
    }

    public void logoutByCookie(String token) {
        AuthSession session = lockedSession(token);
        revoke(session.getUser().getId(), session.getId());
    }

    public void revoke(Long userId, UUID sessionId) {
        if (sessions.revoke(sessionId, userId, Instant.now()) == 0) {
            throw new ResourceNotFoundException("Không tìm thấy phiên đăng nhập.");
        }
    }

    public void logoutAll(Long userId) {
        users.lockById(userId).orElseThrow(InvalidSessionException::new);
        sessions.revokeAll(userId, Instant.now(), "LOGOUT_ALL");
    }

    @Transactional(readOnly = true)
    public List<SessionInfo> list(JwtUtils.Access access) {
        return sessions.findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                        access.userId(), Instant.now()).stream()
                .map(s -> new SessionInfo(s.getId(), s.getDevice(), s.getCreatedAt(), s.getRotatedAt(),
                        s.getExpiresAt(), s.getId().equals(access.sessionId())))
                .toList();
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
