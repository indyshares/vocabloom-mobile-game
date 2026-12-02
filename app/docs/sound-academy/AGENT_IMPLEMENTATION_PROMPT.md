# VOCABLOOM — Sound Academy Engineering Handoff Specification

This specification summarizes non-negotiable engineering invariants for Sound Academy (`VOCABLOOM 2.2.0`):

1. **Navigation**: Keep existing bottom/rail tabs (`nav_menu`, `nav_collection`, `nav_progress`, `nav_profile`). Sound Academy lives inside the Learning Modes hub (`GameMenuScreen`) with a green `"แนะนำ"` (`"Recommended"`) badge and does not lock Flashcards, Quiz, Pronunciation, or SRS Review.
2. **Typography**: Always render IPA strings with `IpaFontFamily` (`dejavu_sans_ipa.ttf`) so `ə ʃ ʒ θ ð ŋ ɡ ɪ ʊ ʌ ɑ ɔ ɜ ɒ ˈ ˌ ː ‿` render cleanly.
3. **Accent Clarity**: Label `British English (SSBE / RP Reference)` and `American English (General American)` explicitly; distinguish English intonation pitch movement from Thai 5 lexical tones.
4. **Honest Audio & Speech Practice**: Disclose TTS fallback clearly (`TTS เสริม`); never emit fake phoneme accuracy percentages for microphone/STT practice.
5. **Persistence & Economy**: Persist progress in Room v5 (`MIGRATION_4_5`), award XP idempotently via `RewardValidationService` / `RewardLedgerEntity` (`20/10/50/100`), and unlock the 11 Sound Academy achievements from real DB state.
6. **Mascot Reuse**: Use `VocabloomAnimatedMascot` (`VOCABLOOM_MASCOT_001`) + `MascotReactionBus`.
