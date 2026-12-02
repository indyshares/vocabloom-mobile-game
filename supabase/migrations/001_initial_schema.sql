-- English Flashcard — Supabase PostgreSQL Content Schema & RLS
-- Single-player, offline-first architecture: NO player progress, SRS, or account tables exist on server.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS headwords (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lemma TEXT NOT NULL,
    normalized_lemma TEXT NOT NULL,
    language_code TEXT NOT NULL DEFAULT 'en',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (normalized_lemma, language_code)
);

CREATE TABLE IF NOT EXISTS word_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    headword_id UUID NOT NULL REFERENCES headwords(id) ON DELETE CASCADE,
    part_of_speech TEXT NOT NULL,
    variant_label TEXT,
    uk_ipa TEXT,
    us_ipa TEXT,
    thai_pronunciation TEXT,
    syllable_text TEXT,
    syllable_count SMALLINT,
    stress_pattern JSONB,
    status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'review', 'approved', 'published', 'archived')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_word_entries_headword_pos_variant
    ON word_entries (headword_id, part_of_speech, COALESCE(variant_label, ''));

CREATE TABLE IF NOT EXISTS meanings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    word_entry_id UUID NOT NULL REFERENCES word_entries(id) ON DELETE CASCADE,
    language_code TEXT NOT NULL,
    definition TEXT NOT NULL,
    sense_order INTEGER NOT NULL DEFAULT 1,
    usage_label TEXT
);

CREATE TABLE IF NOT EXISTS content_sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_name TEXT NOT NULL,
    source_url TEXT,
    publisher TEXT,
    license_name TEXT NOT NULL,
    permission_status TEXT NOT NULL DEFAULT 'pending' CHECK (permission_status IN ('pending', 'permitted', 'restricted', 'unknown')),
    attribution_text TEXT,
    accessed_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS examples (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    word_entry_id UUID NOT NULL REFERENCES word_entries(id) ON DELETE CASCADE,
    sentence TEXT NOT NULL,
    translation TEXT,
    highlighted_text TEXT[],
    example_order INTEGER NOT NULL DEFAULT 1,
    source_id UUID REFERENCES content_sources(id)
);

CREATE TABLE IF NOT EXISTS pronunciations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    word_entry_id UUID NOT NULL REFERENCES word_entries(id) ON DELETE CASCADE,
    accent TEXT NOT NULL CHECK (accent IN ('uk', 'us')),
    audio_path TEXT NOT NULL,
    audio_format TEXT NOT NULL DEFAULT 'mp3',
    duration_ms INTEGER,
    speaker_or_source TEXT
);

CREATE TABLE IF NOT EXISTS word_classifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    word_entry_id UUID NOT NULL REFERENCES word_entries(id) ON DELETE CASCADE,
    scheme TEXT NOT NULL CHECK (scheme IN ('cefr', 'oxford_3000', 'oxford_5000')),
    value TEXT NOT NULL,
    source_id UUID REFERENCES content_sources(id),
    verification_status TEXT NOT NULL DEFAULT 'unverified' CHECK (verification_status IN ('unverified', 'verified', 'rejected')),
    notes TEXT
);

CREATE TABLE IF NOT EXISTS content_source_links (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_id UUID NOT NULL REFERENCES content_sources(id) ON DELETE CASCADE,
    entity_type TEXT NOT NULL CHECK (entity_type IN ('word_entry', 'meaning', 'example', 'pronunciation')),
    entity_id UUID NOT NULL,
    evidence_note TEXT
);

CREATE TABLE IF NOT EXISTS dataset_releases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version TEXT NOT NULL UNIQUE,
    release_notes TEXT NOT NULL DEFAULT '',
    package_path TEXT NOT NULL,
    checksum_sha256 TEXT NOT NULL,
    package_size_bytes BIGINT NOT NULL,
    schema_version INTEGER NOT NULL DEFAULT 1,
    min_app_version TEXT NOT NULL DEFAULT '1.0.0',
    status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'published', 'withdrawn')),
    published_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS dataset_items (
    dataset_release_id UUID NOT NULL REFERENCES dataset_releases(id) ON DELETE CASCADE,
    word_entry_id UUID NOT NULL REFERENCES word_entries(id) ON DELETE CASCADE,
    content_revision INTEGER NOT NULL DEFAULT 1,
    PRIMARY KEY (dataset_release_id, word_entry_id)
);

-- Published read-only views for Android client
CREATE OR REPLACE VIEW published_dataset_manifest AS
SELECT
    version,
    schema_version,
    published_at,
    release_notes,
    package_path,
    package_size_bytes,
    checksum_sha256,
    min_app_version
FROM dataset_releases
WHERE status = 'published'
ORDER BY published_at DESC NULLS LAST;

CREATE OR REPLACE VIEW published_word_entries AS
SELECT
    we.id AS word_entry_id,
    hw.id AS headword_id,
    hw.lemma,
    hw.normalized_lemma,
    we.part_of_speech,
    we.variant_label,
    we.uk_ipa,
    we.us_ipa,
    we.thai_pronunciation,
    we.syllable_text,
    we.syllable_count,
    we.stress_pattern
FROM word_entries we
JOIN headwords hw ON hw.id = we.headword_id
WHERE we.status = 'published';

-- Strict Row-Level Security (RLS)
ALTER TABLE headwords ENABLE ROW LEVEL SECURITY;
ALTER TABLE word_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE meanings ENABLE ROW LEVEL SECURITY;
ALTER TABLE examples ENABLE ROW LEVEL SECURITY;
ALTER TABLE pronunciations ENABLE ROW LEVEL SECURITY;
ALTER TABLE word_classifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE content_sources ENABLE ROW LEVEL SECURITY;
ALTER TABLE content_source_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE dataset_releases ENABLE ROW LEVEL SECURITY;
ALTER TABLE dataset_items ENABLE ROW LEVEL SECURITY;

-- Client-safe read policies: ONLY published content & published dataset releases
CREATE POLICY "Public read published headwords" ON headwords
    FOR SELECT USING (
        EXISTS (SELECT 1 FROM word_entries we WHERE we.headword_id = headwords.id AND we.status = 'published')
    );

CREATE POLICY "Public read published word_entries" ON word_entries
    FOR SELECT USING (status = 'published');

CREATE POLICY "Public read published meanings" ON meanings
    FOR SELECT USING (
        EXISTS (SELECT 1 FROM word_entries we WHERE we.id = meanings.word_entry_id AND we.status = 'published')
    );

CREATE POLICY "Public read published examples" ON examples
    FOR SELECT USING (
        EXISTS (SELECT 1 FROM word_entries we WHERE we.id = examples.word_entry_id AND we.status = 'published')
    );

CREATE POLICY "Public read published pronunciations" ON pronunciations
    FOR SELECT USING (
        EXISTS (SELECT 1 FROM word_entries we WHERE we.id = pronunciations.word_entry_id AND we.status = 'published')
    );

CREATE POLICY "Public read verified classifications" ON word_classifications
    FOR SELECT USING (
        verification_status = 'verified' AND
        EXISTS (SELECT 1 FROM word_entries we WHERE we.id = word_classifications.word_entry_id AND we.status = 'published')
    );

CREATE POLICY "Public read published dataset_releases" ON dataset_releases
    FOR SELECT USING (status = 'published');
