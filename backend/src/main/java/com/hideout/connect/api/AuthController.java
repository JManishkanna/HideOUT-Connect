package com.hideout.connect.api;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    public static final String REFRESH_COOKIE = "hideout_refresh";
    private final AuthService auth;
    private final AppProperties properties;

    public AuthController(AuthService auth, AppProperties properties) {
        this.auth = auth;
        this.properties = properties;
    }

    @PostMapping("/register")
    public ResponseEntity<SessionResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        return session(auth.register(request.name(), request.email(), request.password()), response);
    }

    @PostMapping("/login")
    public ResponseEntity<SessionResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return session(auth.login(request.email(), request.password()), response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<SessionResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String token, HttpServletResponse response) {
        try {
            return session(auth.rotateRefreshToken(token), response);
        } catch (RuntimeException exception) {
            clearCookie(response);
            throw exception;
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String token, HttpServletResponse response) {
        auth.logout(token);
        clearCookie(response);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<SessionResponse> session(AuthService.SessionResult result, HttpServletResponse response) {
        Duration maxAge = Duration.between(Instant.now(), result.refreshExpiresAt());
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, result.refreshToken())
                .httpOnly(true).secure(properties.refresh().cookieSecure()).sameSite("Strict")
                .path("/api/v1/auth").maxAge(maxAge).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(new SessionResponse(result.accessToken(), result.user(), result.couple()));
    }

    private void clearCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true).secure(properties.refresh().cookieSecure()).sameSite("Strict")
                .path("/api/v1/auth").maxAge(Duration.ZERO).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public record RegisterRequest(@NotBlank @Size(max = 80) String name, @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}
    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {}
    public record SessionResponse(String accessToken, AuthService.UserView user, AuthService.CoupleView couple) {}
}
