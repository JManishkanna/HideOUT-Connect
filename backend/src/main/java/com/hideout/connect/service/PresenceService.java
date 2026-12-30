package com.hideout.connect.service;

import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.UserAccountRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PresenceService {
    private static final long HEARTBEAT_WRITE_INTERVAL_SECONDS = 8;
    private final UserAccountRepository users;

    public PresenceService(UserAccountRepository users) {
        this.users = users;
    }

    @Transactional
    public Instant heartbeat(UserAccount authenticatedUser) {
        UserAccount user = users.findById(authenticatedUser.getId())
                .orElseThrow(() -> ApiException.notFound("Profile not found."));
        Instant now = Instant.now();
        if (user.getLastSeenAt() == null
                || user.getLastSeenAt().isBefore(now.minusSeconds(HEARTBEAT_WRITE_INTERVAL_SECONDS))) {
            user.markSeenAt(now);
        }
        return user.getLastSeenAt();
    }
}
