# VOCABLOOM — Sound Academy Exercise Engine

## 1. Data-Driven Architecture
All exercises are parsed from `assets/source_game/sound_academy/curriculum_v220.json` via `SoundAcademyCurriculumRepository` and evaluated deterministically by `SoundAcademyEvaluator`. No quiz answers or options are hardcoded into Compose screens.

## 2. Ten Supported Exercise Types (`SoundExerciseType`)

1. `SOUND_MATCH`: Match an IPA symbol, feature, or acoustic prompt to its target sound or keyword.
2. `LISTEN_AND_CHOOSE`: Play audio (`0.7x` / `1.0x`) and choose the matching word or IPA transcription.
3. `SOUND_SORTING`: Classify words/sounds into phonemic categories (e.g., voiced vs voiceless, short vs long vowel).
4. `MINIMAL_PAIR_BATTLE`: Contrastive two-sound discrimination (e.g., `ship /ʃɪp/` vs `sheep /ʃiːp/`).
5. `MOUTH_POSITION`: Identify place/manner of articulation, tongue height/backness, lip rounding, or vocal-fold vibration.
6. `WORD_BUILDER`: Assemble syllable or phoneme blocks (`prefix` / `onset` / `vowel` / `coda`) to match a target IPA transcription.
7. `STRESS_DETECTIVE`: Tap or select the primary-stressed syllable (`ˈ`) or word in a phrase.
8. `INTONATION_CHALLENGE`: Identify rising (`↗`), falling (`↘`), or fall-rise (`↘↗`) pitch contours and communicative intent.
9. `SHADOWING`: Listen to a model phrase, record locally (`RECORD_AUDIO`) or compare via playback / self-assessment, and mark practice complete (zero fake phoneme percentages).
10. `SOUND_MASTER_QUIZ`: Comprehensive Module 10 integration challenge mixing IPA, minimal pairs, stress, intonation, and connected speech.

## 3. Scoring, Replays & Anti-Farming
- Unlimited replay without XP penalty.
- First completion awards:
  - Exercise pass: `+10 XP`
  - Lesson complete: `+20 XP`
  - Module complete: `+50 XP`
  - Course mastery (Module 10): `+100 XP`
- All XP entries commit idempotently into `RewardLedgerEntity` using deterministic `eventId` keys (`sa_exercise_first_<id>`, `sa_lesson_first_<id>`, `sa_module_first_<id>`, `sa_mastery_first`) so repeat runs grant `0` duplicate first-completion XP.
