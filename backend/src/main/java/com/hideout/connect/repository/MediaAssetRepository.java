package com.hideout.connect.repository;

import com.hideout.connect.domain.MediaAsset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {
    Optional<MediaAsset> findByIdAndCoupleId(UUID id, UUID coupleId);
}
