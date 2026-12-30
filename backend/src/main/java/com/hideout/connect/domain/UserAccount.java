package com.hideout.connect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Entity
@Table(name = "users")
public class UserAccount implements UserDetails {
    @Id
    private UUID id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "couple_id", nullable = false)
    private UUID coupleId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "profile_image_asset_id")
    private UUID profileImageAssetId;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    protected UserAccount() {}

    public UserAccount(String name, String email, String passwordHash, UUID coupleId) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.email = email.toLowerCase(java.util.Locale.ROOT);
        this.passwordHash = passwordHash;
        this.coupleId = coupleId;
        this.createdAt = Instant.now();
        this.lastSeenAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public UUID getCoupleId() { return coupleId; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getProfileImageAssetId() { return profileImageAssetId; }
    public void setProfileImageAssetId(UUID profileImageAssetId) { this.profileImageAssetId = profileImageAssetId; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void markSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
}
