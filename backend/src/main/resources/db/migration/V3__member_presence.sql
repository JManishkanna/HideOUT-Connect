ALTER TABLE users ADD COLUMN last_seen_at TIMESTAMPTZ;
UPDATE users SET last_seen_at = created_at WHERE last_seen_at IS NULL;
CREATE INDEX users_couple_last_seen_idx ON users(couple_id, last_seen_at DESC);
