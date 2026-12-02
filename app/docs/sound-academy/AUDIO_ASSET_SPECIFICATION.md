# VOCABLOOM — Sound Academy Audio Asset Specification

## 1. Audio Licensing Policy

All audio shipped inside or downloaded for Sound Academy adheres strictly to VOCABLOOM's permissive licensing rules enforced by `AudioLicensePolicyValidator`:
- Allowed: `CC0 1.0`, `CC BY 4.0`, `CC BY 3.0`, `CC BY-SA 4.0`, `MIT`, `Apache-2.0`.
- Prohibited: `CC BY-NC`, `CC BY-ND`, `CC BY-NC-SA`, `CC BY-NC-ND`, unlicensed web downloads, copyrighted media.

## 2. Bundled vs Optional Studio Assets

1. **Bundled Offline Acoustic & Pedagogical Cues (`sound_academy_core`)**:
   - Stored in `app/src/main/assets/source_game/sound_academy/audio/` (`CC0-1.0`, SHA-256 verified):
     - Pitch & Intonation glides: `sa_tone_rising.wav`, `sa_tone_falling.wav`, `sa_tone_fall_rise.wav`
     - Stress & Rhythm beats: `sa_rhythm_stress_2_1.wav`, `sa_rhythm_stress_1_2.wav`, `sa_rhythm_sentence_timed.wav`
     - Vowel Length cues: `sa_length_short.wav`, `sa_length_long.wav`
     - Voicing cues: `sa_voicing_voiceless.wav`, `sa_voicing_voiced.wav`
     - Mastery fanfares: `sa_lesson_complete.wav`, `sa_module_complete.wav`
2. **Optional Studio Voice Packs (`sound_academy_uk_audio`, `sound_academy_us_audio`)**:
   - Managed via `SourceGamePackageManager` (`filesDir/source_game/sound_academy_uk_audio/active/` & `sound_academy_us_audio/active/`).
3. **Supplementary TTS Fallback**:
   - When optional studio packs are not downloaded, `SoundAcademyAudioPlayer` plays spoken words/sentences through `PronunciationPlayer` (Android AOSP / eSpeak NG TTS) at `0.68x` (slow) or `1.0x` (normal).
   - UI explicitly labels TTS playback as **supplementary TTS ("TTS เสริม • ไม่ใช่เสียงอ้างอิงโฟนีมสตูดิโอ")** so users are never misled.

## 3. Speech Practice & Self-Assessment
- Stage 2 Shadowing lets users record locally into cache (`AudioRecord` / WAV) or run open-source STT word checks and immediately play back their own recording side-by-side with the model audio.
- **No Fake Scores**: Sound Academy never displays fabricated phoneme-level percentage scores.
