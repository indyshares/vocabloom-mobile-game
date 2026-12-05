# RESOLVE_DATA_INDATABASE.md — Prompt & Remediation Spec for Supabase & Starter Vocabulary Dataset

Use this document as a direct prompt and engineering checklist to audit, clean, and republish the VOCABLOOM cloud database (Supabase PostgreSQL) and bundled `app/src/main/assets/starter_dataset.json`.

---

## 1. Ready-to-Use AI / Engineer Prompt

> Copy everything inside the block below when prompting an LLM or running a Supabase data-cleanup pipeline:

```text
You are a senior English-Thai lexicographer, ESL curriculum designer, and PostgreSQL data engineer.
Audit and repair the vocabulary dataset across the Supabase tables (`headwords`, `word_entries`, `meanings`, `examples`, `pronunciations`, `word_classifications`) and export a clean `starter_dataset.json`.

### Confirmed Defects to Fix
1. **Unnatural / Badly Ordered Thai Meanings (`meanings` where `language_code = 'th'`)**
   - Several entries currently place rare, literal, technical, or wrong-POS senses at `sense_order = 1`.
   - Examples observed in current data:
     - `about` (adverb): `sense_order = 1` is `"ในทิศทางตรงข้าม", "ทั่วๆ"` instead of `"ประมาณ, ราวๆ / รอบๆ"`.
     - `add` (verb): `sense_order = 1` is `"ทำให้รุนแรงขึ้น (เสริม, เพิ่ม)"` instead of `"เพิ่ม, เติม, บวก"`.
     - `above` (adverb): `sense_order = 1` is `"ที่มีอำนาจมากกว่า"` instead of `"ข้างบน, ด้านบน"`.
     - `activity` (noun): `sense_order = 1` is `"การวัดความสามารถในการเกิดปฏิกริยาเคมี"` instead of `"กิจกรรม, การเคลื่อนไหว"`.
   - **Rule:** Reorder or rewrite `sense_order = 1` to the most common, everyday learner-friendly Thai meaning matching `word_entries.part_of_speech`. Remove archaic, overly chemical/academic, or machine-translated fragments from `sense_order = 1`. Format Thai meanings concisely (1–4 words when possible, avoid confusing parenthetical dictionary codes).

2. **POS Mismatch Between `word_entries.part_of_speech`, `meanings`, and `examples`**
   - Examples observed:
     - `address` (`part_of_speech = 'noun'`) has `meanings` `"คำปราศรัย"` and an example using verb syntax: `"Let me first address this very issue of global trade."`
     - `a` (`part_of_speech = 'adjective'`) contains vague/wrong sentence context `"You must not read such books as will do you harm."`
   - **Rule:** Every meaning and example sentence attached to a `word_entry` MUST match `word_entries.part_of_speech`. Move verb usages of `address` to the `verb` `word_entry_id`, and keep noun usages (`ที่อยู่`, `"Please write your home address on the form."`) on the `noun` `word_entry_id`.

3. **HTML Entities, Markup Artifacts, and Inappropriate / Off-Topic Corpus Sentences (`examples`)**
   - Example observed on `activity (noun)`: `"It's like a consenting intellectual S&amp;M activity."` — contains unescaped HTML entity `&amp;` and inappropriate adult context for a general education/CEFR A1–C2 app.
   - Other noise patterns to purge or rewrite:
     - Any `&amp;`, `&quot;`, `&#39;`, `&lt;`, `&gt;`, HTML tags, Wikipedia citation brackets `[1]`, or truncated quote fragments.
     - Adult/NSFW/profanity/graphic violence sentences.
     - Synthetic placeholder templates (e.g., `"Practice using the ... in a clear English sentence."`, `"Use the word ... in a sentence."`).
     - Ultra-short fragments under 5 words (e.g., `aluminium`, `affective`, `consequently` having < 4 words).

4. **Missing Exact Lemma / Blankability Failure in `examples.sentence`**
   - Context-cloze quiz questions blank out the target `lemma`. Roughly 38+ entries currently use an inflected/different form not matched by the headword (e.g. lemma `aide` with example `"aiding"`).
   - **Rule:** Each `word_entry` must have at least one natural example (`example_order = 1`) that:
     - Contains the exact `headwords.lemma` (or clearly listed `highlighted_text` token) as a whole word,
     - Is 6–18 words long, grammatical, family-friendly, and matches the target CEFR level (`A1`–`C2`),
     - Includes an accurate, natural Thai `examples.translation` that does NOT inject `"ประโยคตัวอย่างใช้คำว่า ..."`.

5. **Duplicate / Colliding Thai Primary Meanings Across Confusable Words**
   - Multiple distinct English words currently share identical `sense_order = 1` Thai strings, which can create ambiguous multiple-choice quiz options.
   - **Rule:** Ensure distinct words either have distinct primary Thai wording or clear distinguishing modifiers (e.g., `your` = `"ของคุณ"`, `yours` = `"ของของคุณ / ที่เป็นของคุณ"`, `our` = `"ของเรา"`, `my` = `"ของฉัน"`), and align POS-specific prefixes:
     - Possessive determiners/pronouns -> `"ของ..."`
     - Action/gerund nouns -> `"การ..."`
     - Abstract state nouns -> `"ความ..."`
     - Transitive/action verbs -> active Thai verb phrasing without `"ที่..."` adjective prefix.

6. **Classification Verification (`word_classifications`)**
   - Keep stable `word_entries.id` (e.g. `we_present_noun`) across dataset updates so local SRS `review_states` never break.
   - Verify `scheme` values (`cefr`, `oxford_3000`, `oxford_5000`, `a_level`, `tgat`, `ielts`, `cambridge_evp`, `gse`, `toefl`, `toeic`, `sat_gre_gmat`, `awl`, `ngsl`, `sight_words`, `cu_tep`, `tu_get`) have `verification_status = 'verified'` only when backed by curated reference lists.

### Output Requirements
- Produce parameterized SQL `UPDATE` / `INSERT` statements (or a validated JSON patch matching `starter_dataset.json` schema) grouped by `word_entry_id`.
- Preserve all existing `word_entry_id` and `headword_id` values.
- Never include HTML entities or synthetic placeholders in `meanings.definition`, `examples.sentence`, or `examples.translation`.
```

---

## 2. Database Schema Reference (Supabase PostgreSQL)

Tables involved in dataset authoring & release packaging:

- `headwords` (`id`, `lemma`, `normalized_lemma`, `language_code`)
- `word_entries` (`id`, `headword_id`, `part_of_speech`, `variant_label`, `uk_ipa`, `us_ipa`, `thai_pronunciation`, `syllable_text`, `syllable_count`, `stress_pattern`, `status`)
- `meanings` (`id`, `word_entry_id`, `language_code`, `definition`, `sense_order`, `usage_label`)
- `examples` (`id`, `word_entry_id`, `sentence`, `translation`, `highlighted_text`, `example_order`, `source_id`)
- `pronunciations` (`id`, `word_entry_id`, `accent`, `audio_path`, `audio_format`, `duration_ms`, `speaker_or_source`)
- `word_classifications` (`id`, `word_entry_id`, `scheme`, `value`, `source_id`, `verification_status`, `notes`)
- `dataset_releases` & `dataset_items` (immutable published snapshots with `checksum_sha256`)

---

## 3. SQL Audit Queries for Supabase

Run these read-only diagnostic queries in Supabase SQL Editor to list every row needing cleanup:

### A. Find HTML entities & markup artifacts
```sql
SELECT e.id AS example_id, we.id AS word_entry_id, hw.lemma, e.sentence, e.translation
FROM examples e
JOIN word_entries we ON we.id = e.word_entry_id
JOIN headwords hw ON hw.id = we.headword_id
WHERE e.sentence ~ '&(amp|quot|lt|gt|#39);'
   OR e.sentence ~ '<[^>]+>'
   OR COALESCE(e.translation, '') ~ '&(amp|quot|lt|gt|#39);';
```

### B. Find short / fragment / synthetic examples
```sql
SELECT we.id AS word_entry_id, hw.lemma, we.part_of_speech, e.sentence
FROM examples e
JOIN word_entries we ON we.id = e.word_entry_id
JOIN headwords hw ON hw.id = we.headword_id
WHERE length(trim(e.sentence)) < 18
   OR array_length(regexp_split_to_array(trim(e.sentence), '\s+'), 1) < 4
   OR lower(e.sentence) LIKE 'practice using%'
   OR lower(e.sentence) LIKE '%clear english sentence%'
   OR lower(e.sentence) LIKE '%use the word%';
```

### C. Find examples missing the exact lemma (breaks Context Cloze quiz blanks)
```sql
SELECT we.id AS word_entry_id, hw.lemma, we.part_of_speech, e.sentence
FROM examples e
JOIN word_entries we ON we.id = e.word_entry_id
JOIN headwords hw ON hw.id = we.headword_id
WHERE we.status = 'published'
  AND e.example_order = 1
  AND e.sentence !~* ('\m' || regexp_replace(hw.lemma, '([.*+?^${}()|\[\]\\])', '\\\1', 'g') || '\M');
```

### D. Find entries with duplicate primary Thai meanings (breaks Quiz distractor uniqueness)
```sql
SELECT m.definition, count(*) AS entry_count, array_agg(hw.lemma || ' (' || we.part_of_speech || ')') AS entries
FROM meanings m
JOIN word_entries we ON we.id = m.word_entry_id
JOIN headwords hw ON hw.id = we.headword_id
WHERE m.language_code = 'th'
  AND m.sense_order = 1
  AND we.status = 'published'
GROUP BY m.definition
HAVING count(*) > 1
ORDER BY entry_count DESC;
```

### E. Find potentially bad Thai `sense_order = 1` entries (long/technical glosses or parentheses)
```sql
SELECT we.id AS word_entry_id, hw.lemma, we.part_of_speech, m.definition
FROM meanings m
JOIN word_entries we ON we.id = m.word_entry_id
JOIN headwords hw ON hw.id = we.headword_id
WHERE m.language_code = 'th'
  AND m.sense_order = 1
  AND (
    length(m.definition) > 45
    OR m.definition LIKE '%(%'
    OR m.definition LIKE '%ปฏิกริยา%'
  )
ORDER BY hw.lemma;
```

---

## 4. In-App Safeguards Already Applied
While the database is being cleaned and republished:
- `QuizGenerator.kt` decodes any leftover HTML entities (`&amp;`, `&quot;`, `&#39;`), skips unsafe/synthetic examples, rejects duplicate/overlapping Thai meanings in options, prioritizes confusable word families + same-POS + Thai-prefix-matched distractors, and strips Thai/POS spoilers from `PART_OF_SPEECH` and `HEADWORD_FROM_MEANING` prompts.
- `QuizScreen.kt` hides `PosBadge` prior to answer submission on spoiler-sensitive question types (`PART_OF_SPEECH`, `HEADWORD_FROM_MEANING`, `CONTEXT_CLOZE`) and disables prompt audio before submission on word-recall/cloze questions.
