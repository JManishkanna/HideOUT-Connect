package com.hideout.connect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversations")
public class Conversation {
    @Id
    private UUID id;

    @Column(name = "couple_id", nullable = false, unique = true)
    private UUID coupleId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Conversation() {}

    public Conversation(UUID coupleId) {
        this.id = UUID.randomUUID();
        this.coupleId = coupleId;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCoupleId() { return coupleId; }
}
