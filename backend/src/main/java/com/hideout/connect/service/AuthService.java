package com.hideout.connect.service;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.Invitation;
import com.hideout.connect.domain.RefreshSession;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.CoupleRepository;
import com.hideout.connect.repository.InvitationRepository;
import com.hideout.connect.repository.RefreshSessionRepository;
import com.hideout.connect.repository.UserAccountRepository;
import com.hideout.connect.security.JwtService;
import com.hideout.connect.security.TokenHash;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final java.time.Duration INVITATION_TTL = java.time.Duration.ofDays(7);
    private final UserAccountRepository users;
    private final CoupleRepository couples;
    private final InvitationRepository invitations;
    private final RefreshSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;

    public AuthService(UserAccountRepository users, CoupleRepository couples, InvitationRepository invitations,
            RefreshSessionRepository sessions,
            PasswordEncoder passwordEncoder, JwtService jwtService, AppProperties properties) {
        this.users = users;
        this.couples = couples;
        this.invitations = invitations;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public SessionResult register(String name, String email, String password) {
        validatePasswordEncoding(password);
        String normalizedEmail = normalizeEmail(email);
        ensureEmailAvailable(normalizedEmail);
        Couple couple = couples.save(new Couple("Our HideOUT"));
        UserAccount user = users.save(new UserAccount(name.trim(), normalizedEmail, passwordEncoder.encode(password), couple.getId()));
        return createSession(user);
    }

    @Transactional
    public SessionResult login(String email, String password) {
        validatePasswordEncoding(password);
        UserAccount user = users.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> ApiException.unauthorized("Email or password is incorrect."));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw ApiException.unauthorized("Email or password is incorrect.");
        }
        return createSession(user);
    }

    @Transactional
    public SessionResult acceptInvitation(String token, String name, String email, String password) {
        validatePasswordEncoding(password);
        Invitation invitation = findUsableInvitation(token, true);
        couples.findLockedById(invitation.getCoupleId())
                .orElseThrow(() -> ApiException.notFound("Private space not found"));
        String normalizedEmail = normalizeEmail(email);
        ensureEmailAvailable(normalizedEmail);
        if (users.countByCoupleId(invitation.getCoupleId()) != 1) {
            throw ApiException.conflict("This private space already has two members.");
        }
        invitation.markUsed();
        UserAccount user = users.save(new UserAccount(name.trim(), normalizedEmail, passwordEncoder.encode(password), invitation.getCoupleId()));
        return createSession(user);
    }

    @Transactional(readOnly = true)
    public void validateInvitation(String token) {
        findUsableInvitation(token, false);
    }

    @Transactional
    public CreatedInvitation createInvitation(UserAccount creator) {
        Couple couple = couples.findLockedById(creator.getCoupleId())
                .orElseThrow(() -> ApiException.notFound("Private space not found"));
        if (users.countByCoupleId(couple.getId()) != 1) {
            throw ApiException.conflict("An invitation can only be created while your space has one member.");
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiresAt = Instant.now().plus(INVITATION_TTL);
        invitations.save(new Invitation(couple.getId(), TokenHash.sha256(rawToken), creator.getId(), expiresAt));
        String baseUrl = properties.frontendUrl().replaceAll("/+$", "");
        return new CreatedInvitation(baseUrl + "/invite/" + rawToken, expiresAt);
    }

    @Transactional
    public SessionResult rotateRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("Refresh session is missing or expired.");
        }
        RefreshSession current = sessions.findLockedByTokenHash(TokenHash.sha256(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("Refresh session is missing or expired."));
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(Instant.now())) {
            throw ApiException.unauthorized("Refresh session is missing or expired.");
        }
        current.revoke();
        UserAccount user = users.findById(current.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Refresh session is missing or expired."));
        return createSession(user);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        sessions.findLockedByTokenHash(TokenHash.sha256(rawToken)).ifPresent(RefreshSession::revoke);
    }

    private SessionResult createSession(UserAccount user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant refreshExpiresAt = Instant.now().plus(properties.refresh().ttl());
        sessions.save(new RefreshSession(user.getId(), TokenHash.sha256(refreshToken), refreshExpiresAt));
        Couple couple = couples.findById(user.getCoupleId())
                .orElseThrow(() -> ApiException.notFound("Private space not found"));
        return new SessionResult(jwtService.issue(user), refreshToken, refreshExpiresAt,
                new UserView(user.getId(), user.getName(), user.getEmail()),
                new CoupleView(couple.getId(), couple.getName(), (int) users.countByCoupleId(couple.getId())));
    }

    private Invitation findUsableInvitation(String token, boolean lock) {
        if (token == null || token.length() < 32 || token.length() > 100) {
            throw ApiException.notFound("This invitation is no longer available.");
        }
        String hash = TokenHash.sha256(token);
        Invitation invitation = (lock ? invitations.findLockedByTokenHash(hash) : invitations.findByTokenHash(hash))
                .orElseThrow(() -> ApiException.notFound("This invitation is no longer available."));
        if (invitation.getUsedAt() != null || !invitation.getExpiresAt().isAfter(Instant.now())
                || users.countByCoupleId(invitation.getCoupleId()) != 1) {
            throw ApiException.conflict("This invitation is no longer available.");
        }
        return invitation;
    }

    private void ensureEmailAvailable(String email) {
        if (users.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordEncoding(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be no more than 72 UTF-8 bytes.");
        }
    }

    public record SessionResult(String accessToken, String refreshToken, Instant refreshExpiresAt,
            UserView user, CoupleView couple) {}
    public record UserView(UUID id, String name, String email) {}
    public record CoupleView(UUID id, String name, int memberCount) {}
    public record CreatedInvitation(String url, Instant expiresAt) {}
}
