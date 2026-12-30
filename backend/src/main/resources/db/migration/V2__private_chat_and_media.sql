CREATE TABLE media_assets (
    id UUID PRIMARY KEY,
    couple_id UUID NOT NULL REFERENCES couples(id),
    owner_id UUID NOT NULL REFERENCES users(id),
    public_id VARCHAR(255) NOT NULL UNIQUE,
    resource_type VARCHAR(16) NOT NULL CHECK (resource_type IN ('image', 'video')),
    format VARCHAR(16) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    byte_size BIGINT NOT NULL CHECK (byte_size > 0),
    kind VARCHAR(16) NOT NULL CHECK (kind IN ('PROFILE_PHOTO', 'CHAT_WALLPAPER', 'VOICE_NOTE')),
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX media_assets_couple_id_idx ON media_assets(couple_id);
CREATE INDEX media_assets_owner_id_idx ON media_assets(owner_id);

ALTER TABLE users ADD CONSTRAINT users_id_couple_unique UNIQUE (id, couple_id);
ALTER TABLE media_assets ADD CONSTRAINT media_assets_id_couple_unique UNIQUE (id, couple_id);
ALTER TABLE media_assets ADD CONSTRAINT media_assets_owner_couple_fk
    FOREIGN KEY (owner_id, couple_id) REFERENCES users(id, couple_id);

ALTER TABLE users ADD COLUMN profile_image_asset_id UUID REFERENCES media_assets(id);
ALTER TABLE users ADD CONSTRAINT users_profile_photo_couple_fk
    FOREIGN KEY (profile_image_asset_id, couple_id) REFERENCES media_assets(id, couple_id);
ALTER TABLE couples ADD COLUMN chat_wallpaper_asset_id UUID REFERENCES media_assets(id);
ALTER TABLE couples ADD CONSTRAINT couples_wallpaper_couple_fk
    FOREIGN KEY (chat_wallpaper_asset_id, id) REFERENCES media_assets(id, couple_id);

CREATE TABLE conversations (
    id UUID PRIMARY KEY,
    couple_id UUID NOT NULL UNIQUE REFERENCES couples(id),
    created_at TIMESTAMPTZ NOT NULL
);
ALTER TABLE conversations ADD CONSTRAINT conversations_id_couple_unique UNIQUE (id, couple_id);

CREATE TABLE messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES conversations(id),
    couple_id UUID NOT NULL REFERENCES couples(id),
    sender_id UUID NOT NULL REFERENCES users(id),
    message_type VARCHAR(10) NOT NULL CHECK (message_type IN ('TEXT', 'VOICE')),
    body TEXT,
    media_asset_id UUID REFERENCES media_assets(id),
    voice_duration_seconds INTEGER,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT messages_content_matches_type CHECK (
        (message_type = 'TEXT' AND body IS NOT NULL AND media_asset_id IS NULL AND voice_duration_seconds IS NULL)
        OR
        (message_type = 'VOICE' AND body IS NULL AND media_asset_id IS NOT NULL
            AND voice_duration_seconds IS NOT NULL AND voice_duration_seconds BETWEEN 1 AND 180)
    )
);
ALTER TABLE messages ADD CONSTRAINT messages_conversation_couple_fk
    FOREIGN KEY (conversation_id, couple_id) REFERENCES conversations(id, couple_id);
ALTER TABLE messages ADD CONSTRAINT messages_sender_couple_fk
    FOREIGN KEY (sender_id, couple_id) REFERENCES users(id, couple_id);
ALTER TABLE messages ADD CONSTRAINT messages_media_couple_fk
    FOREIGN KEY (media_asset_id, couple_id) REFERENCES media_assets(id, couple_id);
CREATE INDEX messages_conversation_created_idx ON messages(conversation_id, created_at DESC);
CREATE INDEX messages_couple_id_idx ON messages(couple_id);

INSERT INTO conversations (id, couple_id, created_at)
SELECT gen_random_uuid(), id, created_at FROM couples;
