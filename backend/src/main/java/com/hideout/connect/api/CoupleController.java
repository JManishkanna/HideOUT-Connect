package com.hideout.connect.api;

import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.service.AuthService;
import com.hideout.connect.service.CoupleAuthorizationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/couple")
public class CoupleController {
    private final CoupleAuthorizationService authorization;

    public CoupleController(CoupleAuthorizationService authorization) {
        this.authorization = authorization;
    }

    @GetMapping
    public AuthService.CoupleView current(@AuthenticationPrincipal UserAccount user) {
        var couple = authorization.requireCouple(user);
        return new AuthService.CoupleView(couple.getId(), couple.getName(),
                (int) authorization.memberCount(user));
    }
}
