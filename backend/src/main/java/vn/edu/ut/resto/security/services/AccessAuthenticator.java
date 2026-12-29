package vn.edu.ut.resto.security.services;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.exception.InvalidSessionException;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EUserStatus;
import vn.edu.ut.resto.repository.AuthSessionRepository;
import vn.edu.ut.resto.security.jwt.JwtUtils;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AccessAuthenticator {
    private final JwtUtils jwt;
    private final AuthSessionRepository sessions;

    @Transactional(readOnly = true)
    public UsernamePasswordAuthenticationToken authenticate(String token) {
        JwtUtils.Access access = jwt.parse(token);
        User user = sessions.findByIdAndAccessIdAndRevokedAtIsNullAndExpiresAtAfter(
                access.sessionId(), access.accessId(), Instant.now())
                .orElseThrow(InvalidSessionException::new).getUser();
        if (!user.getId().equals(access.userId()) || user.getStatus() != EUserStatus.ACTIVE) {
            throw new InvalidSessionException();
        }
        UserDetailsImpl principal = UserDetailsImpl.build(user);
        principal.eraseCredentials();
        var auth = UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        auth.setDetails(access);
        return auth;
    }

    public boolean stillActive(JwtUtils.Access access) {
        Instant now = Instant.now();
        return access.expiry().isAfter(now) && sessions.existsByIdAndAccessIdAndRevokedAtIsNullAndExpiresAtAfter(
                access.sessionId(), access.accessId(), now);
    }
}
