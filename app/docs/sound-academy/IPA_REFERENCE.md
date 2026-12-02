# VOCABLOOM — Sound Academy IPA Reference

## 1. Typography & Unicode Glyph Coverage

Sound Academy uses `IpaFontFamily` backed by **DejaVu Sans** (`res/font/dejavu_sans_ipa.ttf` and `dejavu_sans_ipa_bold.ttf`), selected because system and subset Latin fonts lacked critical IPA symbols (`ə ʃ ʒ θ ð ŋ ɡ ɪ ʊ ʌ ɑ ɔ ɜ ɒ ˈ ˌ ː ‿`). `IpaFontFamily` has **100% Unicode coverage (0 missing glyphs)** across all English IPA symbols and diacritics.

## 2. Transcription Notation

- `/.../` **Phonemic (Broad) Transcription**: Shows contrastive phonemes (e.g., `/ˈpɪn/`).
- `[...]` **Phonetic (Narrow) Transcription**: Shows allophonic realization details such as aspiration `[pʰɪn]` or dark L `[fʊɫ]`.
- `ˈ` Primary stress precedes the stressed syllable (`/ˌʌndəˈstænd/`).
- `ˌ` Secondary stress precedes the secondary-stressed syllable.
- `ː` Phonemic length mark on tense/long vowels (`/iː/`, `/ɑː/`, `/ɔː/`, `/uː/`, `/ɜː/`).
- `.` Explicit syllable boundary (`/ˈwɔː.tə/`).
- `‿` Connected speech linking tie bar (`/ən‿ˈæp.əl/`).

## 3. Complete English Consonant Inventory (24 Phonemes)

| Place \ Manner | Bilabial | Labiodental | Dental | Alveolar | Post-Alveolar | Palatal | Velar | Glottal |
|---|---|---|---|---|---|---|---|---|
| **Plosive** | `/p/` `/b/` | | | `/t/` `/d/` | | | `/k/` `/ɡ/` | |
| **Fricative** | | `/f/` `/v/` | `/θ/` `/ð/` | `/s/` `/z/` | `/ʃ/` `/ʒ/` | | | `/h/` |
| **Affricate** | | | | | `/tʃ/` `/dʒ/` | | | |
| **Nasal** | `/m/` | | | `/n/` | | | `/ŋ/` | |
| **Approximant** | `/w/` | | | `/l/` `/r/` | | `/j/` | (`/w/`) | |

*(Left symbol = voiceless, Right symbol = voiced)*

## 4. SSBE / RP Reference Vowel Inventory (12 Monophthongs + 8 Diphthongs)

- **Short Monophthongs (Lax)**: `/ɪ/` (KIT), `/e/` (DRESS), `/æ/` (TRAP), `/ʌ/` (STRUT), `/ɒ/` (LOT), `/ʊ/` (FOOT), `/ə/` (COMMA/SCHWA)
- **Long Monophthongs (Tense)**: `/iː/` (FLEECE), `/ɑː/` (PALM/START), `/ɔː/` (THOUGHT/NORTH), `/uː/` (GOOSE), `/ɜː/` (NURSE)
- **Closing Diphthongs**: `/eɪ/` (FACE), `/aɪ/` (PRICE), `/ɔɪ/` (CHOICE), `/aʊ/` (MOUTH), `/əʊ/` (GOAT)
- **Centering Diphthongs (SSBE)**: `/ɪə/` (NEAR), `/eə/` (SQUARE), `/ʊə/` (CURE)
