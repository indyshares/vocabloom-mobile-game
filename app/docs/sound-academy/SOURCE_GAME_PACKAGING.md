# VOCABLOOM — Sound Academy Source Game Packaging

## 1. Unified Content Delivery Integration

Sound Academy packages register inside `source_game/manifest.json`, `SourceGameModuleId`, and `SourceGamePackageManager` alongside Vocabulary Datasets, Cosmetics, Audio, and Scenes:

| Module ID | Optional | Bundled / Remote Behavior |
|---|---|---|
| `sound_academy_core` | `false` (Required) | Curriculum JSON (`curriculum_v220.json`), 12 CC0 acoustic WAV cues, audio manifest, license metadata, and DejaVu Sans IPA fonts (`0` missing IPA glyphs). |
| `sound_academy_uk_audio` | `true` (Optional) | Optional British English (SSBE / RP Reference) studio audio bundle. When uninstalled, plays via clearly labeled supplementary TTS (`Locale.UK`). |
| `sound_academy_us_audio` | `true` (Optional) | Optional American English (General American) studio audio bundle. When uninstalled, plays via clearly labeled supplementary TTS (`Locale.US`). |
| `sound_academy_illustrations` | `true` (Optional) | Optional supplementary phonetic art packs; vector Canvas mouth diagrams & Vowel Quadrilateral render natively offline in all builds. |

## 2. Integrity, Verification & Rollback
- All archives verify SHA-256 checksum, byte size, Zip-Slip path sanitization, app compatibility (`min_app_version >= 2.2.0`), and `AudioLicensePolicyValidator` rules prior to atomic directory swap (`staging -> active`, `active -> previous`).
- Optional audio packs can be removed safely via `SourceGamePackageManager.removeOptionalModule()` without removing `sound_academy_core`.
