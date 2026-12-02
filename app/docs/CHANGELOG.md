# VOCABLOOM — Changelog

## [2.3.0] — 2026-12-02
### Major Features & Refactorings
1. **Full Mascot Character Reconstruction & Modular Dressing Room System**:
   - Reconstructed canonical VOCABLOOM chicken mascot artwork into a clean equipment-free base character (`base_clean.png`).
   - Added independent modular clothing layers: Headwear, Leaf Accessory, Scarf (Neck Accessory), Backpack (Back Accessory), Outfits (BOTTOM slot / garments), and Footwear slot (`FOOTWEAR`).
   - Implemented 38 independent wearable PNG assets with precise anchors and preview sprites.
   - Built interactive Dressing Room UI with category filters, outfit preview, equipment compatibility, and undo/save/randomize state management.

2. **Gamified Learning Journey Path & Sound Academy**:
   - Redesigned main learning screen with winding game-inspired path (Duolingo-inspired polish with warm claymorphism) containing CEFR units, lesson nodes, treasure chests, and streak counters.
   - Integrated Sound Academy with 10 modules, interactive pronunciation/intonation practice, and acoustic rhythm cues.
   - Updated learning BGM to use `bgm_quiz_groove` (energetic and relaxing upbeat rhythm replacing sleepy calm study tracks per user request).

3. **Dual Theme & Visual Polish**:
   - Crafted comprehensive Warm Chicken Light Theme (`#FFF8EF`) and warm plum-charcoal non-inverted Dark Theme (`#29232A`) with soft 3D claymorphism cards and rounded buttons.
   - Generated custom adaptive launcher icon (`ic_app_foreground.png`, `ic_launcher_background.xml`, `mipmap-*`) and hero mascot artwork.

4. **Progress, Badges & Timezone Safety**:
   - Implemented Room DB `MIGRATION_5_6` supporting monthly achievement badges (Jan-Dec) unlocked via Bangkok timezone (`Asia/Bangkok`).
   - Added 5-item bottom navigation (`หน้าหลัก | คลังคำศัพท์ | เล่น | ความคืบหน้า |โปรไฟล์`) with smooth navigation graph.
   - Comprehensive test suite passing (`gradle :app:testDebugUnitTest`).
