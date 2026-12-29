package vn.edu.ut.resto.exception;

import java.time.Duration;
import java.time.Instant;

public class LoginThrottledException extends RuntimeException {
    private final long retryAfter;

    public LoginThrottledException(Instant now, Instant lockedUntil) {
        super("Đăng nhập sai nhiều lần. Vui lòng thử lại sau.");
        retryAfter = Math.max(1, (Duration.between(now, lockedUntil).toMillis() + 999) / 1000);
    }

    public long getRetryAfter() { return retryAfter; }
}
