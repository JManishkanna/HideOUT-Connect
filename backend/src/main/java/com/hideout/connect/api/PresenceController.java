package com.hideout.connect.api;

import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.service.PresenceService;
import java.time.Instant;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/presence")
public class PresenceController {
    private final PresenceService presence;

    public PresenceController(PresenceService presence) {
        this.presence = presence;
    }

    @PostMapping("/heartbeat")
    public HeartbeatResponse heartbeat(@AuthenticationPrincipal UserAccount user) {
        return new HeartbeatResponse(presence.heartbeat(user));
    }

    public record HeartbeatResponse(Instant lastSeenAt) {}
}
