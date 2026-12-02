-- VOCABLOOM — Migration 003: Content Revision Tracking & Source Game Releases Distribution
-- Ensures server-authoritative updates driven by release_id + content_revision / release_seq
-- rather than app-version gates, and provides published_source_game_manifest + storage path contract.

-- 1. Fix any legacy dataset_releases rows storing duplicate bucket prefixes or blocking min_app_version
UPDATE dataset_releases
SET package_path = regexp_replace(package_path, '^datasets/+', '')
WHERE package_path LIKE 'datasets/%';

UPDATE dataset_releases
SET min_app_version = '1.0.0'
WHERE status = 'published';

-- 2. Add monotonic content_revision and entry_count to dataset_releases
ALTER TABLE dataset_releases
    ADD COLUMN IF NOT EXISTS content_revision BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS entry_count INTEGER NOT NULL DEFAULT 0;

UPDATE dataset_releases
SET content_revision = (EXTRACT(EPOCH FROM published_at) * 1000)::BIGINT
WHERE content_revision = 0 AND published_at IS NOT NULL;

UPDATE dataset_releases dr
SET entry_count = sub.cnt
FROM (
    SELECT dataset_release_id, COUNT(*)::INTEGER AS cnt
    FROM dataset_items
    GROUP BY dataset_release_id
) sub
WHERE dr.id = sub.dataset_release_id
  AND dr.entry_count = 0;

CREATE INDEX IF NOT EXISTS idx_dataset_releases_revision
    ON dataset_releases (status, content_revision DESC, published_at DESC);

-- 3. Update published_dataset_manifest view with id, content_revision, and entry_count
CREATE OR REPLACE VIEW published_dataset_manifest AS
SELECT
    id,
    version,
    content_revision,
    schema_version,
    published_at,
    release_notes,
    package_path,
    package_size_bytes,
    checksum_sha256,
    min_app_version,
    entry_count
FROM dataset_releases
WHERE status = 'published'
ORDER BY content_revision DESC, published_at DESC NULLS LAST;

GRANT SELECT ON published_dataset_manifest TO anon, authenticated;

-- 4. Public read view for published_dataset_items
CREATE OR REPLACE VIEW published_dataset_items AS
SELECT
    di.dataset_release_id,
    di.word_entry_id,
    di.content_revision
FROM dataset_items di
JOIN dataset_releases dr ON dr.id = di.dataset_release_id
WHERE dr.status = 'published';

GRANT SELECT ON published_dataset_items TO anon, authenticated;

CREATE POLICY "Public read items of published releases"
    ON dataset_items
    FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM dataset_releases dr
            WHERE dr.id = dataset_items.dataset_release_id
              AND dr.status = 'published'
        )
    );

-- 5. Source Game Releases table & published manifest view (bucket: source-game)
CREATE TABLE IF NOT EXISTS source_game_releases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    module_id TEXT NOT NULL,
    name_th TEXT NOT NULL DEFAULT '',
    name_en TEXT NOT NULL DEFAULT '',
    version TEXT NOT NULL,
    release_seq BIGINT NOT NULL,
    package_path TEXT NOT NULL,
    package_url TEXT NOT NULL DEFAULT '',
    checksum_sha256 TEXT NOT NULL DEFAULT '',
    signature_sha256 TEXT NOT NULL DEFAULT '',
    package_size_bytes BIGINT NOT NULL DEFAULT 0,
    schema_version INTEGER NOT NULL DEFAULT 1,
    min_app_version TEXT NOT NULL DEFAULT '1.0.0',
    max_app_version TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'draft'
        CHECK (status IN ('draft', 'published', 'withdrawn')),
    published_at TIMESTAMPTZ,
    release_notes TEXT NOT NULL DEFAULT '',
    new_audio_count INTEGER NOT NULL DEFAULT 0,
    updated_audio_count INTEGER NOT NULL DEFAULT 0,
    new_animation_count INTEGER NOT NULL DEFAULT 0,
    updated_animation_count INTEGER NOT NULL DEFAULT 0,
    is_optional BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (module_id, version)
);

CREATE INDEX IF NOT EXISTS idx_source_game_releases_latest
    ON source_game_releases (module_id, status, release_seq DESC);

CREATE OR REPLACE VIEW published_source_game_manifest AS
SELECT DISTINCT ON (module_id)
    id,
    module_id,
    name_th,
    name_en,
    version,
    release_seq,
    package_path,
    package_url,
    checksum_sha256,
    signature_sha256,
    package_size_bytes,
    schema_version,
    min_app_version,
    max_app_version,
    published_at,
    release_notes,
    new_audio_count,
    updated_audio_count,
    new_animation_count,
    updated_animation_count,
    is_optional
FROM source_game_releases
WHERE status = 'published'
ORDER BY module_id, release_seq DESC, published_at DESC NULLS LAST;

ALTER TABLE source_game_releases ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Public read published source game releases"
    ON source_game_releases
    FOR SELECT
    USING (status = 'published');

GRANT SELECT ON published_source_game_manifest TO anon, authenticated;
