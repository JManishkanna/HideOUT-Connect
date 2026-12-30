package com.hideout.connect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.UserAccountRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PresenceServiceTest {
    @Test
    void heartbeatRefreshesAnExpiredLastSeenTimestamp() {
        Couple couple = new Couple("Our HideOUT");
        UserAccount user = new UserAccount("Alex", "alex@example.com", "hashed", couple.getId());
        user.markSeenAt(Instant.now().minusSeconds(60));
        UserAccountRepository users = mock(UserAccountRepository.class);
        when(users.findById(user.getId())).thenReturn(Optional.of(user));

        Instant refreshedAt = new PresenceService(users).heartbeat(user);

        assertEquals(user.getLastSeenAt(), refreshedAt);
        org.junit.jupiter.api.Assertions.assertTrue(refreshedAt.isAfter(Instant.now().minusSeconds(2)));
    }

    @Test
    void heartbeatAvoidsRepeatedDatabaseWritesWithinTheWriteInterval() {
        Couple couple = new Couple("Our HideOUT");
        UserAccount user = new UserAccount("Alex", "alex@example.com", "hashed", couple.getId());
        Instant recentlySeen = Instant.now().minusSeconds(2);
        user.markSeenAt(recentlySeen);
        UserAccountRepository users = mock(UserAccountRepository.class);
        when(users.findById(user.getId())).thenReturn(Optional.of(user));

        Instant returnedAt = new PresenceService(users).heartbeat(user);

        assertEquals(recentlySeen, returnedAt);
        assertEquals(recentlySeen, user.getLastSeenAt());
        verify(users).findById(user.getId());
    }
}
