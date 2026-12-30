package com.hideout.connect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "couples")
public class Couple {
    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "chat_wallpaper_asset_id")
    private UUID chatWallpaperAssetId;

    protected Couple() {}

    public Couple(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getChatWallpaperAssetId() { return chatWallpaperAssetId; }
    public void setChatWallpaperAssetId(UUID chatWallpaperAssetId) { this.chatWallpaperAssetId = chatWallpaperAssetId; }
}
