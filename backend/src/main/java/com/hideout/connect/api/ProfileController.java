package com.hideout.connect.api;

import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.service.ProfileService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/members")
    public List<ProfileService.MemberView> members(@AuthenticationPrincipal UserAccount user) {
        return profiles.members(user);
    }

    @PutMapping(value = "/me/photo", consumes = "multipart/form-data")
    public ProfileService.MemberView updatePhoto(
            @AuthenticationPrincipal UserAccount user, @RequestPart("file") MultipartFile file) {
        return profiles.updatePhoto(user, file);
    }

    @DeleteMapping("/me/photo")
    public ProfileService.MemberView clearPhoto(@AuthenticationPrincipal UserAccount user) {
        return profiles.clearPhoto(user);
    }
}
