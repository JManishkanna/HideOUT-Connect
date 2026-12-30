package com.hideout.connect.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.Invitation;
import com.hideout.connect.repository.CoupleRepository;
import com.hideout.connect.repository.InvitationRepository;
import com.hideout.connect.repository.RefreshSessionRepository;
import com.hideout.connect.repository.UserAccountRepository;
import com.hideout.connect.security.JwtService;
import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.UserAccount;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {
    private UserAccountRepository users;
    private CoupleRepository couples;
    private InvitationRepository invitations;
    private RefreshSessionRepository sessions;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserAccountRepository.class);
        couples = mock(CoupleRepository.class);
        invitations = mock(InvitationRepository.class);
        sessions = mock(RefreshSessionRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        auth = new AuthService(users, couples, invitations, sessions,
                passwordEncoder, jwtService,
                new AppProperties(
                        new AppProperties.Jwt("01234567890123456789012345678901", java.time.Duration.ofMinutes(15)),
                        new AppProperties.Refresh(java.time.Duration.ofDays(30), false),
                        new AppProperties.Cors(java.util.List.of("http://localhost:5173")),
                        "http://localhost:5173",
                        new AppProperties.Cupid("", "gpt-4o-mini", "https://api.openai.com/v1",
                                java.time.Duration.ofSeconds(20)),
                        new AppProperties.Cloudinary("", "", "", "https://api.cloudinary.com/v1_1",
                                8_388_608, 20_971_520)));
    }

    @Test
    void registrationCreatesANewSpaceEvenWhenOtherCouplesAlreadyExist() {
        Couple couple = new Couple("Our HideOUT");
        UserAccount user = new UserAccount("Someone", "someone@example.com", "hashed", couple.getId());
        when(users.findByEmail("someone@example.com")).thenReturn(Optional.empty());
        when(couples.save(org.mockito.ArgumentMatchers.any(Couple.class))).thenReturn(couple);
        when(passwordEncoder.encode("a-very-long-password")).thenReturn("hashed");
        when(users.save(org.mockito.ArgumentMatchers.any(UserAccount.class))).thenReturn(user);
        when(couples.findById(couple.getId())).thenReturn(Optional.of(couple));
        when(users.countByCoupleId(couple.getId())).thenReturn(1L);
        when(jwtService.issue(user)).thenReturn("access-token");

        AuthService.SessionResult result = auth.register("Someone", "someone@example.com", "a-very-long-password");

        org.junit.jupiter.api.Assertions.assertEquals("access-token", result.accessToken());
        verify(couples).save(org.mockito.ArgumentMatchers.any(Couple.class));
        verify(users).save(org.mockito.ArgumentMatchers.any(UserAccount.class));
    }

    @Test
    void registrationRejectsPasswordsThatExceedBcryptByteLimit() {
        assertThrows(ApiException.class, () -> auth.register("Someone", "someone@example.com", "😀".repeat(19)));
        verify(couples, never()).save(org.mockito.ArgumentMatchers.any(Couple.class));
    }

    @Test
    void invitationCannotAddAThirdMember() {
        UUID coupleId = UUID.randomUUID();
        String token = "a".repeat(43);
        Invitation invitation = new Invitation(coupleId, "unused", UUID.randomUUID(), Instant.now().plusSeconds(600));
        when(invitations.findLockedByTokenHash(com.hideout.connect.security.TokenHash.sha256(token)))
                .thenReturn(Optional.of(invitation));
        when(users.countByCoupleId(coupleId)).thenReturn(2L);

        assertThrows(ApiException.class,
                () -> auth.acceptInvitation(token, "Third member", "third@example.com", "a-very-long-password"));

        verify(users, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
