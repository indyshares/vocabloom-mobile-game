# VOCABLOOM — Sound Academy Data Model

## 1. Room Database (`AppDatabase` v5, `MIGRATION_4_5`)

Four Sound Academy persistence tables extend `AppDatabase` cleanly without altering or wiping existing vocabulary/economy tables:

1. `user_sound_progress`:
   - `lessonId` (PK), `moduleId`, `isCompleted`, `bestScorePercent`, `xpClaimed`, `lastStepIndex`, `attemptsCount`, `completedAtMs`, `updatedAtMs`.
2. `user_sound_attempts`:
   - `attemptId` (PK), `lessonId`, `exerciseId`, `exerciseType`, `isCorrect`, `selectedAnswer`, `xpAwarded`, `accentCode`, `timestampMs`.
3. `user_sound_achievements`:
   - `achievementId` (PK), `unlockedAtMs`, `sourceModuleId`. (Synced with `unlocked_achievements` in `PlayerProgressDao`.)
4. `sound_content_version`:
   - `packageId` (PK), `curriculumVersion`, `schemaVersion`, `checksumSha256`, `installedAtMs`.

## 2. Domain Models (`SoundAcademyModels.kt`)

- `SoundCourse`, `SoundModule`, `SoundLesson`, `LessonStep`, `LessonStepKind` (`DISCOVER`, `LISTEN`, `OBSERVE`, `UNDERSTAND`, `PRACTICE`, `CHALLENGE`, `REVIEW`).
- `PhonemeSpec` (IPA, category, voicing, place, manner, vowelHeight, vowelBackness, rounded, longVowel, `ssbeIpa`, `gaIpa`, `ukExampleWord`, `usExampleWord`, `thaiPitfallNote`, `mouthDiagramSpec`).
- `MinimalPairItem` (target vs contrast word, SSBE/GA IPA, distinction focus, audio/TTS cue).
- `PronunciationRule` (id, titleTh/En, summaryTh/En, accentScope, examples).
- `SoundExercise` (exerciseId, lessonId, type, promptTh/En, targetIpa, accentLabel, audioCueId, speechText, options, correctOptionId, explanationTh/En, visualSpec).
- **11 Sound Academy Achievements** mapped in `GamificationEngine` under `AchievementCategory.SOUND_ACADEMY`:
  1. `sa_first_sound` (`First Sound`)
  2. `sa_ipa_explorer` (`IPA Explorer`)
  3. `sa_consonant_collector` (`Consonant Collector`)
  4. `sa_vowel_voyager` (`Vowel Voyager`)
  5. `sa_minimal_pair_master` (`Minimal Pair Master`)
  6. `sa_stress_detective` (`Stress Detective`)
  7. `sa_rhythm_keeper` (`Rhythm Keeper`)
  8. `sa_intonation_expert` (`Intonation Expert`)
  9. `sa_connected_speech_explorer` (`Connected Speech Explorer`)
  10. `sa_sound_scholar` (`Sound Scholar`)
  11. `sa_pronunciation_champion` (`Pronunciation Champion`)
