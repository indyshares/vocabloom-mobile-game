# Database Schema — English Flashcard
**Version:** 1.3

## 1. Design principles
- Separate canonical cloud vocabulary content from local player state.
- A headword may have multiple POS-specific Word Entries.
- Each Word Entry owns its linguistic details and SRS state.
- Player progress remains local and is never synchronized to Supabase.
- Store source and license provenance for content.
- Use stable IDs across dataset releases so local learning state can survive content updates.

## 2. Conceptual relationship
```mermaid
erDiagram
    HEADWORD ||--o{ WORD_ENTRY : has
    WORD_ENTRY ||--o{ MEANING : contains
    WORD_ENTRY ||--o{ EXAMPLE : illustrates
    WORD_ENTRY ||--o{ PRONUNCIATION : spoken_as
    WORD_ENTRY ||--o{ WORD_CLASSIFICATION : classified_by
    WORD_ENTRY ||--o{ CONTENT_SOURCE_LINK : sourced_from
    CONTENT_SOURCE ||--o{ CONTENT_SOURCE_LINK : supports
    DATASET_RELEASE ||--o{ DATASET_ITEM : includes
    WORD_ENTRY ||--o{ DATASET_ITEM : packaged_as
    WORD_ENTRY ||--o| LOCAL_REVIEW_STATE : reviewed_as
```

## 3. Cloud schema — Supabase PostgreSQL
The following is a logical schema. Exact SQL types, indexes, constraints, and RLS policies are finalized during implementation.

### 3.1 `headwords`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| lemma | TEXT | Canonical headword |
| normalized_lemma | TEXT | Search normalization |
| language_code | TEXT | e.g. en |
| created_at | TIMESTAMPTZ | Audit timestamp |
| updated_at | TIMESTAMPTZ | Audit timestamp |

Unique key should prevent duplicate normalized headwords within a language.

### 3.2 `word_entries`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Stable Word Entry ID |
| headword_id | UUID | FK to headwords |
| part_of_speech | TEXT | noun, verb, adjective, adverb, etc. |
| variant_label | TEXT nullable | Optional disambiguation |
| uk_ipa | TEXT nullable | UK IPA |
| us_ipa | TEXT nullable | US IPA |
| thai_pronunciation | TEXT nullable | Learner aid, not IPA |
| syllable_text | TEXT nullable | Display representation |
| syllable_count | SMALLINT nullable | Count |
| stress_pattern | JSONB nullable | Primary/secondary stress |
| status | TEXT | draft, review, approved, published, archived |
| created_at | TIMESTAMPTZ | Audit timestamp |
| updated_at | TIMESTAMPTZ | Audit timestamp |

A uniqueness rule should be defined for headword + POS + variant as appropriate.

### 3.3 `meanings`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| word_entry_id | UUID | FK |
| language_code | TEXT | e.g. th, en |
| definition | TEXT | Meaning |
| sense_order | INTEGER | Display order |
| usage_label | TEXT nullable | formal, informal, etc. |

### 3.4 `examples`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| word_entry_id | UUID | FK |
| sentence | TEXT | Example sentence |
| translation | TEXT nullable | Thai translation |
| highlighted_text | TEXT[] nullable | Terms to highlight |
| example_order | INTEGER | Display order |
| source_id | UUID nullable | Provenance |

### 3.5 `pronunciations`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| word_entry_id | UUID | FK |
| accent | TEXT | uk or us |
| audio_path | TEXT | Supabase Storage object path |
| audio_format | TEXT | mp3, m4a, ogg, etc. |
| duration_ms | INTEGER nullable | Duration |
| speaker_or_source | TEXT nullable | Provenance |

### 3.6 `word_classifications`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| word_entry_id | UUID | FK |
| scheme | TEXT | cefr, oxford_3000, oxford_5000 |
| value | TEXT | A1–C1 or verified list identifier |
| source_id | UUID nullable | Supporting source |
| verification_status | TEXT | unverified, verified, rejected |
| notes | TEXT nullable | Review notes |

Oxford classification must never be inferred solely by an AI model. It requires verified source evidence and permitted use.

### 3.7 `content_sources`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| source_name | TEXT | Source name |
| source_url | TEXT nullable | Reference URL |
| publisher | TEXT nullable | Publisher |
| license_name | TEXT nullable | License / rights |
| permission_status | TEXT | pending, permitted, restricted, unknown |
| attribution_text | TEXT nullable | Required attribution |
| accessed_at | TIMESTAMPTZ nullable | Retrieval date |

### 3.8 `content_source_links`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| source_id | UUID | FK |
| entity_type | TEXT | word_entry, meaning, example, pronunciation |
| entity_id | UUID | Referenced record |
| evidence_note | TEXT nullable | Evidence detail |

### 3.9 `dataset_releases`
| Field | Type | Notes |
|---|---|---|
| id | UUID | Primary key |
| version | TEXT | Semantic or date-based dataset version |
| release_notes | TEXT | Player-facing notes |
| package_path | TEXT | Supabase Storage path |
| checksum_sha256 | TEXT | Integrity check |
| package_size_bytes | BIGINT | Download size |
| schema_version | INTEGER | Dataset schema compatibility |
| min_app_version | TEXT nullable | Minimum compatible app |
| status | TEXT | draft, published, withdrawn |
| published_at | TIMESTAMPTZ nullable | Publication time |

### 3.10 `dataset_items`
| Field | Type | Notes |
|---|---|---|
| dataset_release_id | UUID | FK |
| word_entry_id | UUID | FK |
| content_revision | INTEGER | Included revision |

## 4. Local schema — Room / SQLite
Suggested local entities:

### `LocalWordEntryEntity`
Downloaded Word Entry fields required for offline display and search. Use stable `wordEntryId` from cloud as primary key. Include dataset revision and searchable normalized fields.

### `LocalMeaningEntity`
Meaning rows linked to `wordEntryId`, with language and order.

### `LocalExampleEntity`
Example sentence, translation, highlight ranges/tokens, and order.

### `LocalPronunciationEntity`
Accent, local media path or asset reference, and metadata.

### `LocalClassificationEntity`
CEFR / verified Oxford classification labels and provenance summary.

### `ReviewStateEntity`
| Field | Type | Notes |
|---|---|---|
| wordEntryId | TEXT / UUID | Primary key |
| dueAt | INTEGER | Epoch milliseconds |
| intervalDays | REAL | Current interval |
| easeFactor | REAL | Algorithm parameter |
| repetitions | INTEGER | Successful repetitions |
| lapses | INTEGER | Failed recall count |
| lastReviewedAt | INTEGER nullable | Last review |
| lastRating | TEXT nullable | Rating |
| updatedAt | INTEGER | Local update time |

### `PlayerProfileEntity`
Local profile ID, creation date, current XP, level, and player preferences reference. No personal identity required.

### `ProgressEventEntity`
Local event ledger for XP/stat aggregation, including event type, amount, timestamp, and related entry ID. Define retention/compaction policy.

### `QuestEntity` / `QuestProgressEntity`
Quest definition and local progress for the current quest cycle.

### `AchievementEntity` / `UnlockedAchievementEntity`
Achievement definitions and unlock records.

### `FavoriteEntity`
Favorite Word Entry IDs and creation timestamp.

### `CollectionEntity` / `CollectionItemEntity`
Local collection group and membership.

### `DailyActivityEntity`
Local activity date, study duration, entries reviewed, quiz results, and XP earned.

### `AppSettings`
Use DataStore for preferences such as theme, audio, accent, notification, and update behavior. Do not duplicate preferences in Room without a clear reason.

### `InstalledDatasetEntity`
Installed dataset version, schema version, checksum, install timestamp, and package metadata.

## 5. Data update and migration rules
- Keep stable cloud IDs for unchanged Word Entries.
- Content updates must not reset local SRS state.
- If an entry is removed from a dataset, preserve local review history as an archived/orphaned state or apply a documented migration policy.
- Use Room migrations and test them.
- Dataset package import must validate all foreign keys and required fields before activation.
- Use a staging database or staging tables and transactional activation.

## 6. Backup JSON
Backup should include:
- `backupFormatVersion`
- `appVersion`
- `exportedAt`
- `installedDatasetVersion`
- local profile and preferences (excluding secrets)
- review states
- XP / level / streak state
- quests and achievements
- favorites and collections
- personal statistics

Backup should not need to embed the full vocabulary dataset; the dataset can be downloaded separately. On restore, map local state by stable Word Entry IDs and report entries that are no longer present.

## 7. Privacy boundary
No local player progress tables are replicated to Supabase. Do not add a server-side player table unless the product direction is explicitly changed and privacy implications are reviewed.
