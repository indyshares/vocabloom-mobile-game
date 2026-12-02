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
