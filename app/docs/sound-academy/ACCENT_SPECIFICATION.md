# VOCABLOOM — Sound Academy Accent Specification

## 1. Explicit Reference Accent Labeling

Sound Academy never uses bare ambiguous accent labels. Every transcription, comparison, and audio control explicitly identifies its accent framework:

- **`British English (SSBE / RP Reference)`** (`Accent.UK`)
  - Non-rhotic: post-vocalic `/r/` is silent before consonants or word-finally unless followed by a vowel (linking `/r/`), e.g., `car` `/kɑː/`.
  - 12 monophthongs + 8 diphthongs (includes rounded LOT `/ɒ/` and centering diphthongs `/ɪə eə ʊə/`).
  - BATH lexical set uses `/ɑː/` (e.g., `bath /bɑːθ/`, `ask /ɑːsk/`).
  - GOAT diphthong begins centrally: `/əʊ/`.
  - Intervocalic `/t/` remains an alveolar stop `[t]` (`water /ˈwɔː.tə/`).

- **`American English (General American)`** (`Accent.US`)
  - Rhotic: `/r/` is pronounced after vowels (`car /kɑr/`, NURSE `/ɝ/`, lettER `/ɚ/`).
  - Unrounded LOT `/ɑ/` (merged with PALM `/ɑ/`, and for many speakers merged with THOUGHT `/ɔ/` via COT–CAUGHT).
  - BATH lexical set uses `/æ/` (`bath /bæθ/`).
  - GOAT diphthong begins back-mid: `/oʊ/`.
  - Intervocalic `/t/` before an unstressed vowel typically taps to `[ɾ]` (`water /ˈwɑː.t̬ɚ/`).

## 2. Accent Switching & Fallback Rules
- Syncs with `AppSettings.preferredAccent` as default while permitting instant per-lesson toggling.
- Both accents display IPA side-by-side when differences exist and highlight where a difference is phonemic/lexical vs phonetic realization.
- **Thai-Learner Guardrail**: Sound Academy explicitly clarifies that English stress/intonation pitch movement operates at the word/utterance level and must **not** be mapped onto Thai's 5 lexical tones (สามัญ, เอก, โท, ตี, จัตวา).
