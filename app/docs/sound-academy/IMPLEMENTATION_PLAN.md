# VOCABLOOM — Sound Academy Implementation Plan

1. **IPA Typography & Audio Assets**: Bundle `dejavu_sans_ipa.ttf` + `dejavu_sans_ipa_bold.ttf` (`IpaFontFamily`), synthesize 12 CC0 1.0 pedagogical `.wav` cues, register hashes in `audio_manifest.json`, `license_manifest.json`, and `sound_academy_audio_manifest.json`.
2. **Domain, Curriculum & Packaging**: Create `SoundAcademyModels.kt`, `curriculum_v220.json` (10 modules, 24 consonants, 20 SSBE vowels + GA contrasts, minimal pairs, stress, rhythm, intonation, connected speech, Module 10 assessment), and register Sound Academy packages in `SourceGameModuleId` and `source_game/manifest.json`.
3. **Room v5 & Economy/Achievements**: Add `MIGRATION_4_5`, Sound Academy Room entities & DAO, idempotent `RewardConfig` + `GamificationRepositoryImpl` methods, and 11 achievements in `GamificationEngine`.
4. **Audio Coordinator & Self-Practice Recorder**: Implement `SoundAcademyAudioPlayer` (`GameAudioManager` focus/ducking + `0.7x`/`1.0x` playback + `PronunciationPlayer` supplementary TTS) and `LocalAudioPracticeRecorder` (Stage 2 self-recording playback without fake phoneme %).
5. **Jetpack Compose UI**: Build `SoundAcademyHubScreen`, `SoundModuleDetailScreen`, `SoundLessonScreen`, interactive IPA Consonant & Vowel Quadrilateral Canvas charts, sagittal Mouth/Tongue Articulation diagram, Pitch Contour & Stress Beat visuals, 10-type Exercise Runner, and `VocabloomAnimatedMascot` reactions.
6. **Navigation & i18n**: Integrate Sound Academy card with `"แนะนำ"` badge into `GameMenuScreen` and add routes in `AppNavHost.kt` without adding a bottom tab; update `strings_th.json` and `strings_en.json` with 100% key parity.
7. **Verification**: Add `SoundAcademyTest.kt`, run `gradle :app:testDebugUnitTest` and `compile_applet`.
