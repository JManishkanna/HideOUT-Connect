package com.hideout.connect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_assets")
public class MediaAsset {
    @Id
    private UUID id;

    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "public_id", nullable = false, unique = true, length = 255)
    private String publicId;

    @Column(name = "resource_type", nullable = false, length = 16)
    private String resourceType;

    @Column(nullable = false, length = 16)
    private String format;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "byte_size", nullable = false)
    private long byteSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Kind kind;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MediaAsset() {}

    public MediaAsset(UUID coupleId, UUID ownerId, String publicId, String resourceType,
            String format, String contentType, long byteSize, Kind kind) {
        this.id = UUID.randomUUID();
        this.coupleId = coupleId;
        this.ownerId = ownerId;
        this.publicId = publicId;
        this.resourceType = resourceType;
        this.format = format;
        this.contentType = contentType;
        this.byteSize = byteSize;
        this.kind = kind;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCoupleId() { return coupleId; }
    public UUID getOwnerId() { return ownerId; }
    public String getPublicId() { return publicId; }
    public String getResourceType() { return resourceType; }
    public String getFormat() { return format; }
    public String getContentType() { return contentType; }
    public long getByteSize() { return byteSize; }
    public Kind getKind() { return kind; }
    public Instant getCreatedAt() { return createdAt; }

    public enum Kind { PROFILE_PHOTO, CHAT_WALLPAPER, VOICE_NOTE }
}
