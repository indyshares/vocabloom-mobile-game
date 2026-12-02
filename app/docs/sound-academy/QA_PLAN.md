# VOCABLOOM — Sound Academy QA Plan

## 1. Automated Verification Matrix (`SoundAcademyTest.kt`)

1. **Curriculum Completeness**: Verify 10 modules (`01`..`10`), full 24 consonants, 12 SSBE monophthongs + 8 diphthongs, explicit GA differences, and 7-step lesson structure.
2. **IPA Font Coverage**: Inspect bundled `res/font/dejavu_sans_ipa.ttf` and `dejavu_sans_ipa_bold.ttf` `cmap` tables to confirm 0 missing IPA symbols (`ə ʃ ʒ θ ð ŋ ɡ ɪ ʊ ʌ ɑ ɔ ɜ ɒ ˈ ˌ ː ‿`).
3. **Exercise Engine Coverage**: Validate all 10 `SoundExerciseType` evaluators, immediate feedback, retry without lock, and score calculation.
4. **Database & Migration**: Verify `AppDatabase.MIGRATION_4_5` preserves v4 data while initializing `user_sound_progress`, `user_sound_attempts`, `user_sound_achievements`, and `sound_content_version` across DB close/reopen.
5. **Idempotent XP & Anti-Farming**: Verify 20/10/50/100 XP awards write to `reward_ledger` and never double-grant first-completion XP on replays.
6. **Achievements**: Verify all 11 Sound Academy achievements unlock accurately from real DB lesson/module/exercise progress.
7. **Audio License & Packaging**: Verify `sound_academy/audio/` WAVs match SHA-256 and CC0-1.0 policy, and `SourceGamePackageManager` handles Sound Academy modules cleanly.
8. **Localization & UI**: Verify 100% `strings_th.json`/`strings_en.json` key parity, prominent `"แนะนำ"`/`"Recommended"` badge in `GameMenuScreen`, Light/Dark theme rendering, and zero regression across all existing tests.
