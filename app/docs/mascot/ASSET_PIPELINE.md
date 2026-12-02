# Mascot Asset Pipeline

## Storage & Caching
- **Runtime Cache**: `CharacterAssetCache` loads PNGs lazily from `app/src/main/assets/source_game/` with bounded LRU eviction (`ImageBitmap`).
- **Dressing Room Backdrops**: Stored both in `app/src/main/res/drawable/img_dressing_room_{light,dark}.jpg` (Compose `painterResource` for instant UI display) and mirrored in `source_game/character/dressing_room/room_{day,night}.jpg`.
- **Integrity Verification**: `character_manifest.json` tracks exact `size_bytes` and `sha256` hashes for every reconstructed modular layer (`base_clean`, `part_torso_head`, `part_left_wing`, `part_right_wing`, `part_feet`, `part_eyes_blink`, turnarounds, and sprite sheets).
- **Clean Repo Rule**: Temporary debug render directories (e.g., `tmp_debug/`) are deleted prior to final build verification.
