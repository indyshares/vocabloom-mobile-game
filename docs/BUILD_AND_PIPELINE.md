# VOCABLOOM — Build, Content Pipeline & Maintenance Guide

## 1. Android Build & Environment
- Open the project in Android Studio or build via `gradle assembleDebug` / `gradle :app:testDebugUnitTest`.
- **Supabase Content & Source-Game Sync**:
  - Set `SUPABASE_URL` and `SUPABASE_ANON_KEY` in the **AI Studio Secrets panel** (or `.env` locally; GitHub Actions release builds inject `.env` cleanly from Repository Secrets while `app/build.gradle.kts` explicitly ignores `SUPABASE_SERVICE_ROLE_KEY`, `DATABASE_URL`, and `DIRECT_URL` so privileged keys are never compiled into `BuildConfig`).
  - Without Supabase configured, the app runs 100% offline using the bundled bilingual starter vocabulary dataset and explicitly reports `UpdateCheckState.Error` with a retry button in **Updates** rather than silently claiming to be up to date.

## 2. Supabase Migrations & Automated Corpus Seeding
1. Run migrations in order (either automatically via the seeder script below, or manually in the Supabase SQL Editor):
   - `supabase/migrations/001_initial_schema.sql` — canonical vocabulary tables, `published_dataset_manifest` / `published_word_entries` views, and read-only RLS policies.
   - `supabase/migrations/002_wordbooks_and_c2.sql` — creates the `wordbooks` catalog table (with RLS + views), expands classification schemes for all 15 wordbooks (`oxford_3000`, `oxford_5000`, `cefr`, `a_level`, `tgat`, `ielts`, `cambridge_evp`, `gse`, `toefl`, `toeic`, `sat_gre_gmat`, `awl`, `ngsl`, `sight_words`, `cu_tep`, `tu_get`), and supports CEFR `A1–C2`.
   - `supabase/migrations/003_source_game_releases.sql` — creates `source_game_releases` + `published_source_game_manifest` view, exposes `release_id` and `content_revision` on `published_dataset_manifest`, adds `release_seq` monotonic sequence tracking, and enables `datasets`, `source-game`, and `media` buckets without `min_app_version` blocking older app clients (e.g. `2.2.0` / `2.3.0` / `3.0.0`).
2. **Automated Migration & Seed via `DIRECT_URL` or `DATABASE_URL`**:
   ```bash
   export DIRECT_URL="postgresql://postgres:<password>@db.<project>.supabase.co:5432/postgres"
   # or export DATABASE_URL="..."
   python3 scripts/content_pipeline/seed_and_migrate_supabase.py
   ```
   Useful flags:
   - `--dry-run`: Validates migrations and generates `scripts/content_pipeline/data/seed_all.sql` without connecting to Postgres.
   - `--rebuild-corpus`: Re-downloads and rebuilds `scripts/content_pipeline/data/full_corpus.json`, `app/src/main/assets/starter_dataset.json`, and `dist/<ver>/dataset.zip` before generating SQL / pushing.
3. Upload `.zip` packages to Storage buckets (`datasets` and `source-game`) using bucket-relative paths (`package_path`); `SupabaseContentService` deduplicates bucket prefixes automatically and classifies un-uploaded optional packs as `ModuleDownloadState.PackageNotReady` with a retry action.
4. No player account or progress tables are created in Supabase; SRS, XP, streaks, quests, achievements, journey nodes, monthly badges, favorites, collections, and settings remain local-only in Room (`version = 6`) & DataStore.

## 3. Open-Source Corpus Builder & Content Pipeline CLI
- **Build Multi-Wordbook Open Corpus**:
  ```bash
  python3 scripts/content_pipeline/build_corpus.py
  ```
  Combines curated bilingual starter entries with open-source datasets (CEFR-J v1.5 + Octanove C1–C2, NGSL v1.2, TSL v1.2 TOEIC, Coxhead AWL, Dolch 220 & Fry 1000 Sight Words, and IELTS/TOEFL/SAT/GRE/GMAT/Oxford 5000 open reference sets).
- **Pipeline CLI (`scripts/content_pipeline/pipeline.py`)**:
  ```bash
  python3 scripts/content_pipeline/pipeline.py import --input source.csv --output draft.json
  python3 scripts/content_pipeline/pipeline.py enrich --input draft.json --output review.json
  python3 scripts/content_pipeline/pipeline.py validate --input app/src/main/assets/starter_dataset.json
  python3 scripts/content_pipeline/pipeline.py review-export --input review.json --output review_report.md
  python3 scripts/content_pipeline/pipeline.py approve --input review.json --output approved.json
  python3 scripts/content_pipeline/pipeline.py build-dataset --input scripts/content_pipeline/data/full_corpus.json --version 2.0.0 --out-dir dist/2.0.0
  ```
