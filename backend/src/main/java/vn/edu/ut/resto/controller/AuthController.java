package vn.edu.ut.resto.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.request.LoginRequest;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.JwtResponse;
import vn.edu.ut.resto.dto.response.UserResponse;
import vn.edu.ut.resto.exception.InvalidSessionException;
import vn.edu.ut.resto.mapper.UserMapper;
import vn.edu.ut.resto.security.jwt.JwtUtils;
import vn.edu.ut.resto.security.services.UserDetailsImpl;
import vn.edu.ut.resto.service.AuthService;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private static final String COOKIE = "resto_refresh";
    private final AuthService auth;
    private final UserMapper mapper;

    @Value("${app.auth.cookie-secure}")
    private boolean secure;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<JwtResponse>> login(@Valid @RequestBody LoginRequest request,
            @RequestHeader(value = "User-Agent", required = false) String device) {
        return issued(auth.login(request, device), "Đăng nhập thành công!");
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<JwtResponse>> refresh(
            @CookieValue(value = COOKIE, required = false) String token,
            @RequestHeader(value = "X-Requested-With", required = false) String marker) {
        requireCookieRequest(token, marker);
        return issued(auth.refresh(token), "Đã làm mới phiên đăng nhập.");
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal UserDetailsImpl user) {
        return new ApiResponse<>(200, "Thông tin tài khoản.", mapper.toResponse(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(Authentication authentication,
            @CookieValue(value = COOKIE, required = false) String token,
            @RequestHeader(value = "X-Requested-With", required = false) String marker) {
        if (authentication != null && authentication.getDetails() instanceof JwtUtils.Access access) {
            auth.revoke(access.userId(), access.sessionId());
        } else {
            requireCookieRequest(token, marker);
            auth.logoutByCookie(token);
        }
        return signedOut();
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll(Authentication authentication) {
        auth.logoutAll(access(authentication).userId());
        return signedOut();
    }

    @GetMapping("/sessions")
    public ApiResponse<List<AuthService.SessionInfo>> sessions(Authentication authentication) {
        return new ApiResponse<>(200, "Các phiên đang hoạt động.", auth.list(access(authentication)));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<Void>> revoke(Authentication authentication, @PathVariable UUID id) {
        JwtUtils.Access access = access(authentication);
        auth.revoke(access.userId(), id);
        if (access.sessionId().equals(id)) return signedOut();
        return ResponseEntity.ok(new ApiResponse<>(200, "Đã thu hồi phiên đăng nhập.", null));
    }

    private JwtUtils.Access access(Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof JwtUtils.Access access) return access;
        throw new InvalidSessionException();
    }

    // Non-simple header forces browser preflight, restricted to the configured frontend origin.
    private void requireCookieRequest(String token, String marker) {
        if (token == null || token.isBlank()) throw new InvalidSessionException();
        if (!"XMLHttpRequest".equals(marker)) throw new AccessDeniedException("Thiếu X-Requested-With.");
    }

    private ResponseCookie.ResponseCookieBuilder cookie(String value) {
        return ResponseCookie.from(COOKIE, value).path("/api/auth").httpOnly(true).secure(secure).sameSite("Strict");
    }

    private ResponseEntity<ApiResponse<JwtResponse>> issued(AuthService.IssuedSession issued, String message) {
        var builder = cookie(issued.refreshToken());
        if (issued.rememberMe()) {
            builder.maxAge(Duration.between(Instant.now(), issued.body().getRefreshTokenExpiryTime()));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, builder.build().toString())
                .body(new ApiResponse<>(200, message, issued.body()));
    }

    private ResponseEntity<ApiResponse<Void>> signedOut() {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie("").maxAge(0).build().toString())
                .body(new ApiResponse<>(200, "Đã đăng xuất.", null));
    }
}
