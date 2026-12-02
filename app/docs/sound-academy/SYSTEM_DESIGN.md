# VOCABLOOM — Sound Academy System Design

**Project:** VOCABLOOM Android (`VOCABLOOM 2.2.0`)
**Feature:** Sound Academy — Foundational English Phonetics & Pronunciation Course
**Target Audience:** Thai learners building English sound, IPA, stress, intonation, and connected-speech foundations

---

## 1. Architectural Overview

Sound Academy is implemented as a first-class learning mode inside the existing VOCABLOOM Clean/MVVM architecture without introducing a separate app, extra bottom navigation tab, or disconnected XP balance.

```
UI Layer (Jetpack Compose M3 + Claymorphism Light/Dark)
 ├── GameMenuScreen ("เล่น" Hub): Prominent Sound Academy card + green "แนะนำ" / "Recommended" badge
 ├── SoundAcademyHubScreen: 10-Module Learning Path, Interactive Consonant & Vowel IPA Charts, Accent Selector, Mastery Bar, Mascot Tutor
 ├── SoundModuleDetailScreen: Module overview, accent notes, lesson sequence, completion state
 └── SoundLessonScreen: 7-Step Flow (Discover -> Listen -> Observe -> Understand -> Practice -> Challenge -> Review)
      ├── Custom Canvas Articulatory Diagrams (Sagittal Mouth/Tongue + Voicing + Airflow + Vowel Quadrilateral)
      ├── Stress Beat & Pitch Contour Visuals
      ├── 10-Type Data-Driven Exercise Runner
      └── Stage 2 Shadowing & Self-Recording Playback Comparison

Domain & Logic Layer
 ├── SoundAcademyModels.kt (Modules, Lessons, Phonemes, MinimalPairs, Exercises, PronunciationRules)
 ├── SoundAcademyCurriculumParser & Evaluator (Data-driven JSON loader + Exercise validator)
 ├── GamificationEngine (+11 Sound Academy achievements in AchievementCategory.SOUND_ACADEMY)
 └── RewardConfig (Idempotent XP awards: 20 lesson / 10 exercise / 50 module / 100 mastery)

Audio & Speech Layer
 ├── SoundAcademyAudioPlayer (Coordinates GameAudioManager AudioFocus/ducking, bundled CC0 acoustic cues, optional UK/US studio packs, & PronunciationPlayer TTS with explicit supplementary labeling)
 ├── LocalAudioPracticeRecorder (Optional RECORD_AUDIO Stage 2 self-recording & playback comparison; zero fake phoneme %)
 └── IpaFontFamily (DejaVu Sans & Bold TTFs verified 0 missing IPA glyphs)

Data & Packaging Layer
 ├── Room v5 (MIGRATION_4_5): user_sound_progress, user_sound_attempts, user_sound_achievements, sound_content_version
 ├── SourceGamePackageManager: sound_academy_core, sound_academy_uk_audio, sound_academy_us_audio, sound_academy_illustrations
 └── assets/source_game/sound_academy/curriculum_v220.json
```

## 2. Core Design Decisions

1. **Non-Blocking Foundational Design**: Users see `"แนะนำ"` (`Recommended`), yet Flashcards, Quiz, Pronunciation, and SRS Review remain immediately accessible without forced gating.
2. **Honest Accent & Audio Architecture**: Every phoneme, transcription, and audio source explicitly specifies `British English (SSBE / RP Reference)` vs `American English (General American)`. Supplementary Android/open-source TTS never disguises itself as phoneme-perfect studio recording.
3. **Zero Fake Phoneme Scoring**: Stage 1 evaluates deterministic listening/IPA/minimal-pair/stress/intonation tasks. Stage 2 provides local microphone recording playback & self-assessment (or word-level STT check) without fabricated phoneme accuracy percentages.
4. **Canonical Mascot Reuse**: `VocabloomAnimatedMascot` (`VOCABLOOM_MASCOT_001`) reacts via `MascotReactionBus` across lesson discovery, correct/incorrect attempts, and mastery milestones.
