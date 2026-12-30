package com.hideout.connect.service;

import com.hideout.connect.domain.MediaAsset;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.UserAccountRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {
    private final CoupleAuthorizationService authorization;
    private final UserAccountRepository users;
    private final MediaService media;

    public ProfileService(CoupleAuthorizationService authorization, UserAccountRepository users, MediaService media) {
        this.authorization = authorization;
        this.users = users;
        this.media = media;
    }

    @Transactional(readOnly = true)
    public List<MemberView> members(UserAccount viewer) {
        UUID coupleId = authorization.requireCouple(viewer).getId();
        return users.findAllByCoupleIdOrderByCreatedAtAsc(coupleId).stream()
                .map(member -> new MemberView(member.getId(), member.getName(), member.getProfileImageAssetId(),
                        member.getProfileImageAssetId() == null ? null
                                : media.url(member.getProfileImageAssetId(), coupleId, MediaAsset.Kind.PROFILE_PHOTO)))
                .toList();
    }

    @Transactional
    public MemberView updatePhoto(UserAccount authenticatedUser, MultipartFile file) {
        authorization.requireCouple(authenticatedUser);
        UserAccount user = users.findById(authenticatedUser.getId())
                .orElseThrow(() -> ApiException.notFound("Profile not found."));
        MediaAsset asset = media.store(file, user, MediaAsset.Kind.PROFILE_PHOTO);
        user.setProfileImageAssetId(asset.getId());
        return new MemberView(user.getId(), user.getName(), asset.getId(), media.url(asset));
    }

    @Transactional
    public MemberView clearPhoto(UserAccount authenticatedUser) {
        authorization.requireCouple(authenticatedUser);
        UserAccount user = users.findById(authenticatedUser.getId())
                .orElseThrow(() -> ApiException.notFound("Profile not found."));
        user.setProfileImageAssetId(null);
        return new MemberView(user.getId(), user.getName(), null, null);
    }

    public record MemberView(UUID id, String name, UUID avatarAssetId, String avatarUrl) {}
}
