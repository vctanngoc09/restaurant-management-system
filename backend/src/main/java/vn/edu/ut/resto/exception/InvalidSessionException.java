package vn.edu.ut.resto.exception;

import org.springframework.security.core.AuthenticationException;

public class InvalidSessionException extends AuthenticationException {
    public InvalidSessionException() {
        super("Phiên đăng nhập không hợp lệ hoặc đã hết hạn.");
    }
}
