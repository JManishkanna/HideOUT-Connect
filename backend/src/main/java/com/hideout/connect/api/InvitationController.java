package com.hideout.connect.api;

import com.hideout.connect.api.AuthController.SessionResponse;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invitations")
public class InvitationController {
    private final AuthService auth;
    private final AppProperties properties;

    public InvitationController(AuthService auth, AppProperties properties) {
        this.auth = auth;
        this.properties = properties;
    }

    @GetMapping("/{token}/validate")
    public ValidationResponse validate(@PathVariable String token) {
        auth.validateInvitation(token);
        return new ValidationResponse(true, "You have a place waiting in a private HideOUT.");
    }

    @PostMapping
    public AuthService.CreatedInvitation create(@AuthenticationPrincipal UserAccount user) {
        return auth.createInvitation(user);
    }

    @PostMapping("/accept")
    public ResponseEntity<SessionResponse> accept(@Valid @RequestBody AcceptRequest request, HttpServletResponse response) {
        AuthService.SessionResult result = auth.acceptInvitation(request.token(), request.name(), request.email(), request.password());
        Duration maxAge = Duration.between(Instant.now(), result.refreshExpiresAt());
        ResponseCookie cookie = ResponseCookie.from(AuthController.REFRESH_COOKIE, result.refreshToken())
                .httpOnly(true).secure(properties.refresh().cookieSecure()).sameSite("Strict")
                .path("/api/v1/auth").maxAge(maxAge).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(new SessionResponse(result.accessToken(), result.user(), result.couple()));
    }

    public record AcceptRequest(@NotBlank @Size(min = 32, max = 100) String token,
            @NotBlank @Size(max = 80) String name, @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}
    public record ValidationResponse(boolean valid, String message) {}
}
