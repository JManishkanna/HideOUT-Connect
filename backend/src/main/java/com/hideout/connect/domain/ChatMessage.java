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
@Table(name = "messages")
public class ChatMessage {
    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Column(name = "sender_id", nullable = false)
    private UUID senderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 10)
    private Type type;

    @Column(columnDefinition = "text")
    private String body;

    @Column(name = "media_asset_id")
    private UUID mediaAssetId;

    @Column(name = "voice_duration_seconds")
    private Integer voiceDurationSeconds;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChatMessage() {}

    public ChatMessage(UUID conversationId, UUID coupleId, UUID senderId, Type type,
            String body, UUID mediaAssetId, Integer voiceDurationSeconds) {
        this.id = UUID.randomUUID();
        this.conversationId = conversationId;
        this.coupleId = coupleId;
        this.senderId = senderId;
        this.type = type;
        this.body = body;
        this.mediaAssetId = mediaAssetId;
        this.voiceDurationSeconds = voiceDurationSeconds;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getConversationId() { return conversationId; }
    public UUID getCoupleId() { return coupleId; }
    public UUID getSenderId() { return senderId; }
    public Type getType() { return type; }
    public String getBody() { return body; }
    public UUID getMediaAssetId() { return mediaAssetId; }
    public Integer getVoiceDurationSeconds() { return voiceDurationSeconds; }
    public Instant getCreatedAt() { return createdAt; }

    public enum Type { TEXT, VOICE }
}
