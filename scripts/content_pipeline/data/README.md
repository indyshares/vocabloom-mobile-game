# VOCABLOOM Bilingual Supabase SQL Seed & Migration Files

All files in this directory are idempotent (`ON CONFLICT ... DO UPDATE`), transaction-wrapped (`BEGIN; ... COMMIT;`), and safe to re-run against PostgreSQL / Supabase.

## Verified Dataset Summary (v2.0.0)
- **Headwords:** 17,401
- **Word Entries (Lemma + POS + Variant):** 19,696
- **Meanings (EN + TH):** 48,639 (100% Thai definitions included: 19,696 / 19,696 entries)
- **Examples (EN + Thai Translation):** 19,696 (100% Thai example translations included: 19,696 / 19,696 entries)
- **Pronunciations (UK + US):** 39,392
- **Wordbook Classifications:** 122,854
  - `oxford_3000`: 3,887 POS entries (3,048 headwords parsed from UK & US PDFs)
  - `oxford_5000`: 6,089 POS entries (5,063 headwords parsed from UK & US PDFs)
  - `cefr`: 19,696 (`A1: 1,434`, `A2: 1,555`, `B1: 3,169`, `B2: 5,550`, `C1: 4,316`, `C2: 3,672`)
  - `cambridge_evp`: 19,671
  - `gse`: 19,696
  - `ngsl`: 4,031
  - `awl`: 1,710
  - `toeic`: 5,226
  - `ielts`: 3,973
  - `toefl`: 4,721
  - `sat_gre_gmat`: 10,562
  - `sight_words`: 1,607
  - `tgat`: 4,522
  - `a_level`: 4,507
  - `cu_tep`: 6,838
  - `tu_get`: 6,118

## Execution Order
Run the 58 SQL files in strict numerical order (`00` -> `07`):
1. `00_schema_and_sources.sql` (schema migrations, `wordbooks`, `content_sources`)
2. `01_headwords_part01.sql` .. `01_headwords_part04.sql`
3. `02_word_entries_part01.sql` .. `02_word_entries_part06.sql`
4. `03_meanings_part01.sql` .. `03_meanings_part11.sql`
5. `04_examples_part01.sql` .. `04_examples_part07.sql`
6. `05_pronunciations_part01.sql` .. `05_pronunciations_part07.sql`
7. `06_word_classifications_part01.sql` .. `06_word_classifications_part21.sql`
8. `07_dataset_release.sql` (`dataset_releases` + `dataset_items`)

### Apply Automatically via `DIRECT_URL` or `DATABASE_URL`
```bash
python3 scripts/content_pipeline/seed_and_migrate_supabase.py
```
Or with `psql`:
```bash
for f in scripts/content_pipeline/data/*.sql; do
  psql "$DIRECT_URL" -v ON_ERROR_STOP=1 -f "$f"
done
```
