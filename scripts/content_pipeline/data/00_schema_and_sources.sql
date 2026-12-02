-- Auto-generated idempotent Supabase schema migrations, wordbooks catalog & content sources
BEGIN;

-- === 001_initial_schema.sql ===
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


-- === 002_wordbooks_and_c2.sql ===
-- English Flashcard — Migration 002: Wordbooks Catalog, C2 Support & Expanded Classification Schemes
-- Idempotent migration safe for repeated execution via DIRECT_URL / DATABASE_URL.

-- 1. Wordbooks metadata catalog (15 study books / curricula; Oxford grouped as oxford_3000 + oxford_5000)
CREATE TABLE IF NOT EXISTS wordbooks (
    code TEXT PRIMARY KEY,
    group_code TEXT NOT NULL,
    display_name TEXT NOT NULL,
    short_label TEXT NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('framework', 'exam_international', 'exam_thai', 'academic_frequency', 'foundation')),
    description TEXT NOT NULL,
    source_name TEXT NOT NULL,
    license_name TEXT NOT NULL,
    source_url TEXT,
    sort_order INTEGER NOT NULL DEFAULT 100,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Expand word_classifications.scheme constraint to support all 15 wordbook curricula
ALTER TABLE word_classifications
    DROP CONSTRAINT IF EXISTS word_classifications_scheme_check;

ALTER TABLE word_classifications
    ADD CONSTRAINT word_classifications_scheme_check CHECK (
        scheme IN (
            'cefr',
            'oxford_3000',
            'oxford_5000',
            'a_level',
            'tgat',
            'ielts',
            'cambridge_evp',
            'gse',
            'toefl',
            'toeic',
            'sat_gre_gmat',
            'awl',
            'ngsl',
            'sight_words',
            'cu_tep',
            'tu_get'
        )
    );

-- Helpful index for fast wordbook + verification queries
CREATE INDEX IF NOT EXISTS idx_word_classifications_scheme_value
    ON word_classifications (scheme, value)
    WHERE verification_status = 'verified';

-- Helpful unique constraint for idempotent classification upserts
CREATE UNIQUE INDEX IF NOT EXISTS uq_word_classifications_entry_scheme_value
    ON word_classifications (word_entry_id, scheme, value);

-- 3. Seed Wordbooks Catalog
INSERT INTO wordbooks (code, group_code, display_name, short_label, category, description, source_name, license_name, source_url, sort_order)
VALUES
    ('cefr', 'cefr', 'CEFR (A1–C2)', 'CEFR', 'framework', 'Common European Framework of Reference from beginner A1 to mastery C2.', 'CEFR-J v1.5 & Octanove C1-C2 Vocabulary Profile (olp-en-cefrj)', 'CC BY-SA 4.0', 'https://github.com/openlanguageprofiles/olp-en-cefrj', 10),
    ('oxford_3000', 'oxford', 'Oxford 3000 Core', 'Oxford 3000', 'framework', 'Core 3,000 high-frequency English words aligned with CEFR.', 'Open CEFR-Oxford Core Cross-Reference', 'Editorial Reference', 'https://www.oxfordlearnersdictionaries.com/', 20),
    ('oxford_5000', 'oxford', 'Oxford 5000 Expanded', 'Oxford 5000', 'framework', 'Expanded B2–C1 vocabulary building on the core 3,000.', 'Open CEFR-Oxford Expanded Cross-Reference', 'Editorial Reference', 'https://www.oxfordlearnersdictionaries.com/', 21),
    ('cambridge_evp', 'cambridge_evp', 'Cambridge English Vocabulary Profile', 'Cambridge EVP', 'framework', 'Learner proficiency vocabulary mapped across A1–C2 bands.', 'Open CEFR-J / Octanove EVP Cross-Alignment', 'CC BY-SA 4.0 / Reference Alignment', 'https://github.com/openlanguageprofiles/olp-en-cefrj', 30),
    ('gse', 'gse', 'GSE (Global Scale of English)', 'GSE', 'framework', 'Granular 10–90 proficiency scale mapped across A1–C2.', 'GSE-CEFR Band Cross-Reference (22–90)', 'Open Reference Mapping', 'https://github.com/openlanguageprofiles/olp-en-cefrj', 40),
    ('ielts', 'ielts', 'IELTS', 'IELTS', 'exam_international', 'Academic and General Training vocabulary for IELTS Band 5.5–8.5+.', 'Open IELTS Vocabulary Corpus (sholvoir/vocabulary)', 'Open Educational List', 'https://github.com/sholvoir/vocabulary', 50),
    ('toefl', 'toefl', 'TOEFL', 'TOEFL', 'exam_international', 'TOEFL iBT university academic reading and listening vocabulary.', 'Open TOEFL Vocabulary Corpus (sholvoir/vocabulary)', 'Open Educational List', 'https://github.com/sholvoir/vocabulary', 60),
    ('toeic', 'toeic', 'TOEIC (Test of English for International Communication)', 'TOEIC', 'exam_international', 'Workplace and international business English from the TOEIC Service List.', 'TOEIC Service List (TSL v1.1/1.2 - Browne, Culligan & Phillips)', 'CC BY-SA 4.0', 'https://www.newgeneralservicelist.com/toeic-list', 70),
    ('sat_gre_gmat', 'sat_gre_gmat', 'SAT / GRE / GMAT', 'SAT/GRE/GMAT', 'exam_international', 'Advanced analytical, verbal reasoning, and graduate-level vocabulary.', 'Open SAT, GRE & GMAT Vocabulary Corpora', 'Open Educational List', 'https://github.com/sholvoir/vocabulary', 80),
    ('tgat', 'tgat', 'TGAT (TGAT1 English Communication)', 'TGAT', 'exam_thai', 'Thai university entrance communicative English expressions & core vocabulary.', 'Curated Thai TGAT1 Core Curriculum Alignment (NGSL + CEFR A2–B2)', 'Editorial Open Alignment', NULL, 90),
    ('a_level', 'a_level', 'A-Level (TCAS English)', 'A-Level', 'exam_thai', 'Thai TCAS A-Level reading comprehension, academic, and contextual vocabulary.', 'Curated Thai TCAS A-Level Alignment (AWL + CEFR B1–C1)', 'Editorial Open Alignment', NULL, 100),
    ('cu_tep', 'cu_tep', 'CU-TEP', 'CU-TEP', 'exam_thai', 'Chulalongkorn University Test of English Proficiency academic vocabulary.', 'Curated CU-TEP Academic Alignment (AWL + TOEFL + CEFR B2–C1)', 'Editorial Open Alignment', NULL, 110),
    ('tu_get', 'tu_get', 'TU-GET', 'TU-GET', 'exam_thai', 'Thammasat University General English Test reading & vocabulary.', 'Curated TU-GET Academic Alignment (AWL + IELTS + CEFR B2–C2)', 'Editorial Open Alignment', NULL, 120),
    ('awl', 'awl', 'AWL (Academic Word List)', 'AWL', 'academic_frequency', '570 academic word families compiled by Averil Coxhead.', 'Academic Word List (Averil Coxhead / machine_readable_wordlists)', 'Open Academic Resource', 'https://github.com/lpmi-13/machine_readable_wordlists', 130),
    ('ngsl', 'ngsl', 'NGSL (New General Service List)', 'NGSL', 'academic_frequency', 'High-frequency core 2,800 words covering >92% of general English text.', 'New General Service List (NGSL v1.01/1.2 - Browne, Culligan & Phillips)', 'CC BY-SA 4.0', 'https://www.newgeneralservicelist.com/', 140),
    ('sight_words', 'sight_words', 'Sight Words (Dolch / Fry Word Lists)', 'Sight Words', 'foundation', 'Essential instant-recognition words from Dolch & Fry reading lists.', 'Dolch 220 & Fry 1000 Instant Sight Words', 'Public Domain', 'https://github.com/sholvoir/vocabulary', 150)
ON CONFLICT (code) DO UPDATE SET
    group_code = EXCLUDED.group_code,
    display_name = EXCLUDED.display_name,
    short_label = EXCLUDED.short_label,
    category = EXCLUDED.category,
    description = EXCLUDED.description,
    source_name = EXCLUDED.source_name,
    license_name = EXCLUDED.license_name,
    source_url = EXCLUDED.source_url,
    sort_order = EXCLUDED.sort_order,
    is_active = EXCLUDED.is_active;

-- 4. RLS & Read-Only Published Views
ALTER TABLE wordbooks ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read active wordbooks" ON wordbooks;
CREATE POLICY "Public read active wordbooks" ON wordbooks
    FOR SELECT USING (is_active = TRUE);

DROP POLICY IF EXISTS "Public read permitted content_sources" ON content_sources;
CREATE POLICY "Public read permitted content_sources" ON content_sources
    FOR SELECT USING (permission_status = 'permitted');

CREATE OR REPLACE VIEW published_wordbooks AS
SELECT
    code,
    group_code,
    display_name,
    short_label,
    category,
    description,
    source_name,
    license_name,
    source_url,
    sort_order
FROM wordbooks
WHERE is_active = TRUE
ORDER BY sort_order ASC;

CREATE OR REPLACE VIEW published_word_classifications AS
SELECT
    wc.id,
    wc.word_entry_id,
    wc.scheme,
    wc.value,
    wc.verification_status,
    wc.notes,
    cs.source_name,
    cs.license_name
FROM word_classifications wc
JOIN word_entries we ON we.id = wc.word_entry_id
LEFT JOIN content_sources cs ON cs.id = wc.source_id
WHERE we.status = 'published'
  AND wc.verification_status = 'verified';


-- === Seed content_sources ===
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('698d2661-fdf7-5b2e-8a31-8ffb418033c3', 'Official Oxford 3000 & Oxford 5000 PDFs (British & American, Alphabetical & CEFR)', 'https://www.oxfordlearnersdictionaries.com/wordlists/', 'Open Educational Source', 'Educational Reference (User-Provided PDFs)', 'permitted', 'Sourced from Official Oxford 3000 & Oxford 5000 PDFs (British & American, Alphabetical & CEFR) (Educational Reference (User-Provided PDFs))', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('3659b470-f1c1-59db-a60f-4957d5a93b7d', 'CEFR-J Vocabulary Profile v1.5 (olp-en-cefrj)', 'https://github.com/openlanguageprofiles/olp-en-cefrj', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from CEFR-J Vocabulary Profile v1.5 (olp-en-cefrj) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('1d45ee54-ef01-5cab-9458-e9bf895786f7', 'Octanove Vocabulary Profile C1-C2 v1.0 (olp-en-cefrj)', 'https://github.com/openlanguageprofiles/olp-en-cefrj', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from Octanove Vocabulary Profile C1-C2 v1.0 (olp-en-cefrj) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('9ee17126-3430-56e8-a569-f45e7f0fbe83', 'Cambridge YLE Vocabulary Dataset (Starters/Movers/Flyers)', 'https://github.com/ozbonus/yle-vocabulary-dataset', 'Open Educational Source', 'Open Educational Dataset', 'permitted', 'Sourced from Cambridge YLE Vocabulary Dataset (Starters/Movers/Flyers) (Open Educational Dataset)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('1dc915bc-d7c6-5cb0-a890-c63698e45b3b', 'New General Service List (NGSL v1.2)', 'https://www.newgeneralservicelist.com/', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from New General Service List (NGSL v1.2) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('0f64900a-82cb-5791-9e1e-ac70a7068a4a', 'TOEIC Service List (TSL v1.2)', 'https://www.newgeneralservicelist.com/toeic-list', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from TOEIC Service List (TSL v1.2) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('ac7d0e06-17ff-53d1-a291-127f635dfd0a', 'Business Service List (BSL v1.2)', 'https://www.newgeneralservicelist.com/', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from Business Service List (BSL v1.2) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('413a6087-2f01-58fe-8e02-cc40464da45f', 'Cambridge Business English Certificate Corpus (BEC)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Cambridge Business English Certificate Corpus (BEC) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('4204f546-8bd4-50f8-bc2f-76934c2fe76a', 'Academic Word List (Averil Coxhead)', 'https://github.com/lpmi-13/machine_readable_wordlists', 'Open Educational Source', 'Open Academic Resource', 'permitted', 'Sourced from Academic Word List (Averil Coxhead) (Open Academic Resource)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('6915e2d0-bec5-5f6e-87fe-1ec171895142', 'New Academic Word List (NAWL v1.2)', 'https://www.newgeneralservicelist.com/', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from New Academic Word List (NAWL v1.2) (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('160160de-561e-5dca-822c-e014bde37920', 'Dolch 220 Sight Words', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Public Domain', 'permitted', 'Sourced from Dolch 220 Sight Words (Public Domain)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('007c29d2-9ae9-5f74-8c5d-337f86bcd854', 'Fry 1000 Instant Sight Words', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Public Domain', 'permitted', 'Sourced from Fry 1000 Instant Sight Words (Public Domain)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('f0ed5425-5a63-5a1e-b8f1-b14361e3a643', 'Open IELTS Vocabulary Corpus (sholvoir/vocabulary)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Open IELTS Vocabulary Corpus (sholvoir/vocabulary) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('d0f59c88-239b-58d1-aec9-50f4644c17ba', 'Open TOEFL Vocabulary Corpus (sholvoir/vocabulary)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Open TOEFL Vocabulary Corpus (sholvoir/vocabulary) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('516114b7-7ecb-5952-9b72-a53f7b3cb0e1', 'Open SAT Vocabulary Corpus (sholvoir/vocabulary)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Open SAT Vocabulary Corpus (sholvoir/vocabulary) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('78ec7d6f-111f-5017-b09e-19944c282a55', 'Open GRE Vocabulary Corpus (sholvoir/vocabulary)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Open GRE Vocabulary Corpus (sholvoir/vocabulary) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('7d3ce4e9-483a-5f95-9aaf-cffcaca28332', 'Open GMAT Vocabulary Corpus (sholvoir/vocabulary)', 'https://github.com/sholvoir/vocabulary', 'Open Educational Source', 'Open Educational List', 'permitted', 'Sourced from Open GMAT Vocabulary Corpus (sholvoir/vocabulary) (Open Educational List)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('503629a8-015b-5369-9428-f1594acfbc92', 'NECTEC LEXiTRON English-Thai Dictionary', 'https://github.com/pureexe/node-thaidict', 'Open Educational Source', 'NECTEC LEXiTRON Open Academic License', 'permitted', 'Sourced from NECTEC LEXiTRON English-Thai Dictionary (NECTEC LEXiTRON Open Academic License)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('342628c5-9370-5257-b57f-b58d4c51fe6e', 'OPUS Tatoeba / TED2020 / QED EN-TH Parallel Sentences', 'https://opus.nlpl.eu/', 'Open Educational Source', 'CC BY / Open Parallel Corpus', 'permitted', 'Sourced from OPUS Tatoeba / TED2020 / QED EN-TH Parallel Sentences (CC BY / Open Parallel Corpus)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('807a3f9f-6a1e-544a-84fe-a69b16bada0c', 'Wordset Open English Dictionary', 'https://github.com/wordset/wordset-dictionary', 'Open Educational Source', 'CC BY-SA 4.0', 'permitted', 'Sourced from Wordset Open English Dictionary (CC BY-SA 4.0)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('e5eb7406-cb73-5b46-bbf7-8c8f286f94a2', 'Vocabloom Curated Bilingual Corpus', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'Vocabloom Curated Bilingual Corpus', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('5417daeb-e497-51d6-b849-a961ae4b519e', 'CEFR-J v1.5, Octanove C1-C2 & Oxford PDFs', NULL, 'Open Reference', 'CC BY-SA 4.0', 'permitted', 'CEFR-J v1.5, Octanove C1-C2 & Oxford PDFs', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('1b908aa5-1425-5031-8c9e-2b35396f6b1e', 'Official Oxford 3000 PDFs (UK & US)', NULL, 'Open Reference', 'Educational Reference', 'permitted', 'Official Oxford 3000 PDFs (UK & US)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('7c4b8897-24d8-5591-8c43-96c80d622c11', 'Cambridge YLE & CEFR-J / Octanove EVP Alignment', NULL, 'Open Reference', 'CC BY-SA 4.0', 'permitted', 'Cambridge YLE & CEFR-J / Octanove EVP Alignment', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('0c88fc7d-954e-5790-873a-0e4e4cdcd43f', 'GSE-CEFR Band Cross-Reference (22-90)', NULL, 'Open Reference', 'Open Reference Mapping', 'permitted', 'GSE-CEFR Band Cross-Reference (22-90)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('a1994e9e-2984-5914-ad65-03a76d52e8be', 'Dolch 220 & Fry 1000 Instant Words', NULL, 'Open Reference', 'Public Domain', 'permitted', 'Dolch 220 & Fry 1000 Instant Words', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('68c8c4c0-3c3e-58f6-8548-5caf801d82b4', 'Thai TGAT1 Core Alignment (NGSL + Oxford 3000 A1-B2)', NULL, 'Open Reference', 'Editorial Open Alignment', 'permitted', 'Thai TGAT1 Core Alignment (NGSL + Oxford 3000 A1-B2)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('028f4e3a-de48-5ac9-aa95-70583de1a0c9', 'Official Oxford 5000 PDFs (UK & US Core + Expanded)', NULL, 'Open Reference', 'Educational Reference', 'permitted', 'Official Oxford 5000 PDFs (UK & US Core + Expanded)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('560aea45-3ad7-5dc7-8921-73e5860a13d2', 'TOEIC Service List (TSL v1.2), BSL v1.2 & BEC', NULL, 'Open Reference', 'CC BY-SA 4.0', 'permitted', 'TOEIC Service List (TSL v1.2), BSL v1.2 & BEC', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('3aee47ac-674c-5f36-8710-92b180b68192', 'Open IELTS Vocabulary Corpus', NULL, 'Open Reference', 'Open Educational List', 'permitted', 'Open IELTS Vocabulary Corpus', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('27bc1247-06fc-5ec4-9a2f-e03942f5d16d', 'Thai TCAS A-Level Alignment (Oxford 3000/5000 B1-C1 + AWL)', NULL, 'Open Reference', 'Editorial Open Alignment', 'permitted', 'Thai TCAS A-Level Alignment (Oxford 3000/5000 B1-C1 + AWL)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('ef51f6b7-578f-5c04-af85-45bda6565b75', 'Open TOEFL Vocabulary Corpus', NULL, 'Open Reference', 'Open Educational List', 'permitted', 'Open TOEFL Vocabulary Corpus', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('35715e13-a9da-5f3e-85c8-ad50246a446e', 'CU-TEP Academic Alignment (TOEFL + AWL + Oxford B2-C1)', NULL, 'Open Reference', 'Editorial Open Alignment', 'permitted', 'CU-TEP Academic Alignment (TOEFL + AWL + Oxford B2-C1)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('60973b32-e2b4-51cc-ae6d-38dbeeed225c', 'TU-GET Academic Alignment (IELTS + AWL + Oxford B2-C2)', NULL, 'Open Reference', 'Editorial Open Alignment', 'permitted', 'TU-GET Academic Alignment (IELTS + AWL + Oxford B2-C2)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('a110dd51-489c-55a0-b6ed-1a97adb47784', 'Open SAT / GRE / GMAT Corpora', NULL, 'Open Reference', 'Open Educational List', 'permitted', 'Open SAT / GRE / GMAT Corpora', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('0e23d084-e6a7-59a3-9829-1002a75a5a63', 'Academic Word List (Coxhead 570) & NAWL v1.2', NULL, 'Open Reference', 'Open Academic Resource', 'permitted', 'Academic Word List (Coxhead 570) & NAWL v1.2', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('cca704ba-b71f-5bb6-be22-69ac65ac7196', 'OPUS Tatoeba (EN-TH)', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'OPUS Tatoeba (EN-TH)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('f5c20d4a-850b-5377-9fc1-8ba7b2208244', 'OPUS TED2020 (EN-TH)', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'OPUS TED2020 (EN-TH)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('17c38c02-a91b-54da-a44e-328905771102', 'OPUS QED (EN-TH)', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'OPUS QED (EN-TH)', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('ed6e46bd-8e21-5beb-b175-5faa4521e8a0', 'Wordset / Exam Corpus + Thai Gloss', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'Wordset / Exam Corpus + Thai Gloss', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) VALUES ('a685926b-741b-5831-be84-4fc1c9581ee6', 'Vocabloom Bilingual Template', NULL, 'Curated', 'Editorial Corpus', 'permitted', 'Vocabloom Bilingual Template', now()) ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;
COMMIT;
