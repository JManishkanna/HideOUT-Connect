package com.hideout.connect.service;

import com.hideout.connect.domain.MediaAsset;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.MediaAssetRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {
    private final MediaAssetRepository assets;
    private final CloudinaryStorageService storage;

    public MediaService(MediaAssetRepository assets, CloudinaryStorageService storage) {
        this.assets = assets;
        this.storage = storage;
    }

    public MediaAsset store(MultipartFile file, UserAccount user, MediaAsset.Kind kind) {
        var stored = storage.upload(file, user.getCoupleId(), kind);
        return assets.save(new MediaAsset(user.getCoupleId(), user.getId(), stored.publicId(),
                stored.resourceType(), stored.format(), stored.contentType(), stored.byteSize(), kind));
    }

    public String url(UUID mediaId, UUID coupleId, MediaAsset.Kind expectedKind) {
        MediaAsset asset = assets.findByIdAndCoupleId(mediaId, coupleId)
                .orElseThrow(() -> ApiException.notFound("Media not found."));
        if (asset.getKind() != expectedKind) {
            throw ApiException.notFound("Media not found.");
        }
        return storage.privateDownloadUrl(asset);
    }

    public MediaAsset require(UUID mediaId, UUID coupleId, MediaAsset.Kind expectedKind) {
        MediaAsset asset = assets.findByIdAndCoupleId(mediaId, coupleId)
                .orElseThrow(() -> ApiException.notFound("Media not found."));
        if (asset.getKind() != expectedKind) {
            throw ApiException.notFound("Media not found.");
        }
        return asset;
    }

    public String url(MediaAsset asset) {
        return storage.privateDownloadUrl(asset);
    }
}
