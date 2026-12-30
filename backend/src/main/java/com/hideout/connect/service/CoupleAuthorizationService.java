package com.hideout.connect.service;

import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.CoupleRepository;
import com.hideout.connect.repository.UserAccountRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CoupleAuthorizationService {
    private final CoupleRepository couples;
    private final UserAccountRepository users;

    public CoupleAuthorizationService(CoupleRepository couples, UserAccountRepository users) {
        this.couples = couples;
        this.users = users;
    }

    public Couple requireCouple(UserAccount authenticatedUser) {
        UUID coupleId = authenticatedUser.getCoupleId();
        Couple couple = couples.findById(coupleId)
                .orElseThrow(() -> ApiException.notFound("Private space not found"));
        long memberCount = users.countByCoupleId(coupleId);
        if (memberCount < 1 || memberCount > 2) {
            throw ApiException.conflict("Private space membership is invalid");
        }
        return couple;
    }

    public long memberCount(UserAccount authenticatedUser) {
        requireCouple(authenticatedUser);
        return users.countByCoupleId(authenticatedUser.getCoupleId());
    }
}
