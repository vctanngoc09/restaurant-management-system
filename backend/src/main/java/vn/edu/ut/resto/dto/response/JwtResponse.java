package vn.edu.ut.resto.dto.response;

import java.time.Instant;

public class JwtResponse {
    private String token;
    private String type = "Bearer";

    // Sử dụng object UserResponse lồng vào bên trong
    private UserResponse user;
    private final Instant expiryTime;
    private final Instant refreshTokenExpiryTime;

    public JwtResponse(String token, UserResponse user, Instant expiryTime, Instant refreshTokenExpiryTime) {
        this.expiryTime = expiryTime;
        this.refreshTokenExpiryTime = refreshTokenExpiryTime;
        this.token = token;
        this.type = "Bearer";
        this.user = user;
    }

    public Instant getExpiryTime() { return expiryTime; }
    public Instant getRefreshTokenExpiryTime() { return refreshTokenExpiryTime; }

    // --- Getters và Setters ---
    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public UserResponse getUser() {
        return user;
    }

    public void setUser(UserResponse user) {
        this.user = user;
    }
}
